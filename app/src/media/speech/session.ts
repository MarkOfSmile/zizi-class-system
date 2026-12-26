/**
 * 评测会话状态机。
 *
 * <p>职责：校验平台与凭证、切换音频模式、采集 PCM、按凭证模式选择「模拟评测」或
 * 「原生模块 + 腾讯实时评测」、停止时等待结果、取消与失败清理。页面只关心
 * start/stop/cancel 与结果，不直接接触原生模块。</p>
 */
import type { EventSubscription } from 'expo';
import { bytesToBase64 } from './base64';
import { isCredentialComplete } from './credentials';
import { SpeechError, SPEECH_CANCELED_CODE } from './errors';
import { buildMockResult } from './mock';
import type { SpeechNativeModule } from './nativeTypes';
import type {
  SpeechCredential,
  SpeechPcmBuffer,
  SpeechPcmStream,
  SpeechPurpose,
  SpeechRawResult,
  SpeechSessionState,
  SpeechStartParams,
} from './types';

/** 录音不足 0.5 秒按「没听清」处理，不计遍数。 */
const MIN_RECORDING_MS = 500;
/** 停止后等待结果的默认上限：15 秒。 */
const DEFAULT_STOP_TIMEOUT_MS = 15_000;

/** 会话依赖；测试可注入假实现。 */
export interface SpeechSessionDeps {
  /** iOS 且原生模块可用。 */
  isSupported(): boolean;
  native: SpeechNativeModule | null;
  requestPermission(): Promise<boolean>;
  setAudioMode(mode: { allowsRecording: boolean; playsInSilentMode: boolean }): Promise<void>;
  createPcmStream(onBuffer: (buffer: SpeechPcmBuffer) => void): SpeechPcmStream | Promise<SpeechPcmStream>;
  now(): number;
  stopTimeoutMs?: number;
}

/** 命令式 API 与 Hook 共用的引擎。 */
export interface SpeechSessionEngine {
  start(params: SpeechStartParams & { pcmStream?: SpeechPcmStream }): Promise<void>;
  stop(): Promise<SpeechRawResult>;
  cancel(): Promise<void>;
  handleBuffer(buffer: SpeechPcmBuffer): void;
  getState(): SpeechSessionState;
}

function canceledError(): SpeechError {
  return new SpeechError('canceled', '评测已取消');
}

function serviceError(error: unknown): SpeechError {
  if (error instanceof SpeechError) {
    return error;
  }
  const message = error instanceof Error && error.message
    ? error.message
    : '评分服务暂时不可用，请重试';
  return new SpeechError('service', message);
}

function mapNativeError(payload: { code: number; message: string }): SpeechError {
  if (payload.code === SPEECH_CANCELED_CODE) {
    return new SpeechError('canceled', payload.message || '评测已取消', payload.code);
  }
  return new SpeechError('service', payload.message || '评分服务暂时不可用，请重试', payload.code);
}

/**
 * 取出评测结果本体。
 *
 * <p>腾讯实时接口的回调消息形如 {@code {code, message, final, result}}，其中
 * {@code result} 是评测结果；SDK 原样回传整条消息，且 {@code result} 在部分版本里
 * 是 JSON 字符串。这里逐层取出，兼容结果被再次编码以及直接返回结果本体的旧格式。</p>
 */
function unwrapSpeechResult(value: unknown, depth = 0): unknown {
  if (depth >= 3) {
    return value;
  }
  if (typeof value === 'string') {
    let parsed: unknown;
    try {
      parsed = JSON.parse(value);
    } catch {
      return value;
    }
    return unwrapSpeechResult(parsed, depth + 1);
  }
  if (typeof value !== 'object' || value === null || Array.isArray(value)) {
    return value;
  }
  const record = value as Record<string, unknown>;
  if (record.result !== undefined && record.result !== null) {
    return unwrapSpeechResult(record.result, depth + 1);
  }
  return record;
}

function parseRawResult(raw: string): SpeechRawResult {
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    throw new SpeechError('service', '评测结果格式异常');
  }
  if (typeof parsed === 'object' && parsed !== null && !Array.isArray(parsed)) {
    const envelope = parsed as { code?: unknown; message?: unknown; result?: unknown };
    const code = typeof envelope.code === 'string' ? Number(envelope.code) : envelope.code;
    if (typeof code === 'number' && Number.isFinite(code) && code !== 0
      && (envelope.result === undefined || envelope.result === null)) {
      const message = typeof envelope.message === 'string' && envelope.message
        ? envelope.message
        : '评测失败，请重试';
      throw new SpeechError('service', message, code);
    }
  }
  const result = unwrapSpeechResult(parsed);
  if (typeof result !== 'object' || result === null || Array.isArray(result)) {
    throw new SpeechError('service', '评测结果格式异常');
  }
  return result as SpeechRawResult;
}

/** 由一段 Int16 PCM 估算音量，映射到腾讯 onVolume 的 0~120。 */
function estimateVolume(buffer: SpeechPcmBuffer): number | null {
  try {
    const samples = new Int16Array(buffer.data);
    if (samples.length === 0) {
      return null;
    }
    const step = Math.max(1, Math.floor(samples.length / 512));
    let sum = 0;
    let count = 0;
    for (let index = 0; index < samples.length; index += step) {
      const normalized = samples[index] / 32768;
      sum += normalized * normalized;
      count += 1;
    }
    if (count === 0) {
      return null;
    }
    const rms = Math.sqrt(sum / count);
    if (rms <= 0) {
      return 0;
    }
    const decibels = 20 * Math.log10(rms);
    const level = ((decibels + 60) / 60) * 120;
    return Math.min(120, Math.max(0, level));
  } catch {
    return null;
  }
}

/** 创建评测会话引擎。 */
export function createSpeechSessionEngine(deps: SpeechSessionDeps): SpeechSessionEngine {
  const stopTimeoutMs = deps.stopTimeoutMs ?? DEFAULT_STOP_TIMEOUT_MS;

  let state: SpeechSessionState = 'idle';
  let generation = 0;
  let credential: SpeechCredential | null = null;
  let referenceText = '';
  let purpose: SpeechPurpose = 'reading';
  let startedAt = 0;
  let stream: SpeechPcmStream | null = null;
  let subscriptions: EventSubscription[] = [];
  let lastResult: string | null = null;
  let nativeError: SpeechError | null = null;
  let onVolume: ((volume: number) => void) | undefined;
  let smoothedVolume = -1;
  let audioModeActive = false;

  function removeSubscriptions(): void {
    subscriptions.forEach((subscription) => subscription.remove());
    subscriptions = [];
  }

  async function restoreAudioMode(): Promise<void> {
    if (!audioModeActive) {
      return;
    }
    audioModeActive = false;
    try {
      await deps.setAudioMode({ allowsRecording: false, playsInSilentMode: true });
    } catch (error) {
      console.warn('[speech] 恢复音频模式失败', error);
    }
  }

  function resetSession(): void {
    state = 'idle';
    credential = null;
    referenceText = '';
    purpose = 'reading';
    startedAt = 0;
    onVolume = undefined;
    lastResult = null;
    nativeError = null;
    smoothedVolume = -1;
  }

  async function cleanupSession(cancelNative: boolean): Promise<void> {
    const currentStream = stream;
    stream = null;
    try {
      currentStream?.stop();
    } catch {
      // 停止采集失败不阻断清理。
    }
    removeSubscriptions();
    if (cancelNative && deps.native) {
      try {
        await deps.native.cancel();
      } catch {
        // 原生模块已结束或不可用时忽略。
      }
    }
    await restoreAudioMode();
    resetSession();
  }

  function subscribeNative(targetGeneration: number): void {
    const native = deps.native;
    if (!native) {
      return;
    }
    subscriptions = [
      native.addListener('onSpeechResult', (payload) => {
        if (targetGeneration !== generation) {
          return;
        }
        if (typeof payload.result === 'string' && payload.result.length > 0) {
          lastResult = payload.result;
        }
      }),
      native.addListener('onSpeechError', (payload) => {
        if (targetGeneration !== generation || state === 'canceling' || state === 'idle') {
          return;
        }
        nativeError = mapNativeError(payload);
      }),
      native.addListener('onSpeechFinish', () => {
        // 结果由 onSpeechResult 收集；onFinish 只表示原生侧结束。
      }),
      native.addListener('onSpeechLog', () => {
        // 日志仅用于排障，不进入业务状态。
      }),
    ];
  }

  function buildNativeConfig(input: SpeechCredential, text: string) {
    return {
      appId: input.appId ?? '',
      secretId: input.secretId ?? '',
      secretKey: input.secretKey ?? '',
      token: input.token ?? '',
      refText: text,
      engineType: input.engineType ?? '16k_en',
      evalMode: input.evalMode ?? 1,
      scoreCoeff: input.scoreCoeff ?? 1,
      vadInterval: 0,
      vadVolume: 20,
      connectTimeout: 3000,
    };
  }

  function reportVolume(buffer: SpeechPcmBuffer): void {
    if (!onVolume) {
      return;
    }
    const level = estimateVolume(buffer);
    if (level === null) {
      return;
    }
    smoothedVolume = smoothedVolume < 0 ? level : smoothedVolume * 0.6 + level * 0.4;
    onVolume(Math.round(smoothedVolume));
  }

  function handleBuffer(buffer: SpeechPcmBuffer): void {
    if (state !== 'recording') {
      return;
    }
    reportVolume(buffer);
    if (credential?.mode !== 'tencent' || !deps.native) {
      return;
    }
    try {
      deps.native.feed(bytesToBase64(new Uint8Array(buffer.data)));
    } catch (error) {
      console.warn('[speech] 送入音频失败', error);
    }
  }

  async function stopNative(native: SpeechNativeModule): Promise<void> {
    let timer: ReturnType<typeof setTimeout> | undefined;
    try {
      await Promise.race([
        native.stop(),
        new Promise<never>((_resolve, reject) => {
          timer = setTimeout(() => {
            reject(new SpeechError('service', '评测超时'));
          }, stopTimeoutMs);
        }),
      ]);
    } catch (error) {
      try {
        await native.cancel();
      } catch {
        // 已结束。
      }
      throw error instanceof SpeechError
        ? error
        : new SpeechError('service', '评分服务暂时不可用，请重试');
    } finally {
      if (timer) {
        clearTimeout(timer);
      }
    }
  }

  async function start(input: SpeechStartParams & { pcmStream?: SpeechPcmStream }): Promise<void> {
    if (state !== 'idle') {
      throw new SpeechError('session', '评测正在进行中');
    }
    if (!deps.isSupported()) {
      throw new SpeechError('unsupported', '当前设备暂不支持朗读评测');
    }
    const text = input.referenceText?.trim() ?? '';
    if (!text) {
      throw new SpeechError('service', '参考文本不能为空');
    }
    if (input.credential.mode === 'tencent') {
      if (!isCredentialComplete(input.credential)) {
        throw new SpeechError('service', '评测凭证不完整');
      }
      if (!deps.native) {
        throw new SpeechError('unsupported', '当前设备暂不支持朗读评测');
      }
    }

    generation += 1;
    const currentGeneration = generation;
    state = 'starting';
    credential = input.credential;
    referenceText = text;
    purpose = input.purpose ?? 'reading';
    onVolume = input.onVolume;
    lastResult = null;
    nativeError = null;
    smoothedVolume = -1;

    try {
      const granted = await deps.requestPermission();
      if (currentGeneration !== generation) {
        throw canceledError();
      }
      if (!granted) {
        throw new SpeechError('permission', '请在系统设置中允许使用麦克风后重试');
      }

      await deps.setAudioMode({ allowsRecording: true, playsInSilentMode: true });
      audioModeActive = true;
      if (currentGeneration !== generation) {
        throw canceledError();
      }

      if (input.credential.mode === 'tencent') {
        subscribeNative(currentGeneration);
        await deps.native?.start(buildNativeConfig(input.credential, text));
        if (currentGeneration !== generation) {
          throw canceledError();
        }
      }

      const pcmStream = input.pcmStream ?? await deps.createPcmStream(handleBuffer);
      if (currentGeneration !== generation) {
        pcmStream.stop();
        throw canceledError();
      }
      stream = pcmStream;
      await pcmStream.start();
      if (currentGeneration !== generation) {
        throw canceledError();
      }

      startedAt = deps.now();
      state = 'recording';
    } catch (error) {
      await cleanupSession(true);
      if (currentGeneration !== generation) {
        throw canceledError();
      }
      throw serviceError(error);
    }
  }

  async function stop(): Promise<SpeechRawResult> {
    if (state !== 'recording') {
      throw new SpeechError('session', '当前没有进行中的评测');
    }
    state = 'stopping';
    const duration = Math.max(0, deps.now() - startedAt);
    const currentStream = stream;
    stream = null;
    try {
      currentStream?.stop();
    } catch {
      // 停止采集失败不阻断取结果。
    }

    try {
      if (duration < MIN_RECORDING_MS) {
        if (deps.native && credential?.mode === 'tencent') {
          try {
            await deps.native.cancel();
          } catch {
            // 已结束。
          }
        }
        throw new SpeechError('no-speech', '录音太短');
      }

      // 自动化测试的 mock 凭证在本地生成结果；本地开发与联调走真实腾讯结果。
      if (credential?.mode === 'mock') {
        return buildMockResult(referenceText, duration, purpose);
      }
      if (!deps.native) {
        throw new SpeechError('unsupported', '当前设备暂不支持朗读评测');
      }

      await stopNative(deps.native);
      if (nativeError) {
        throw nativeError;
      }
      if (!lastResult) {
        throw new SpeechError('no-speech', '没有收到评测结果');
      }
      return parseRawResult(lastResult);
    } finally {
      removeSubscriptions();
      await restoreAudioMode();
      resetSession();
    }
  }

  async function cancel(): Promise<void> {
    if (state === 'idle') {
      return;
    }
    generation += 1;
    state = 'canceling';
    const currentStream = stream;
    stream = null;
    try {
      currentStream?.stop();
    } catch {
      // 忽略采集停止错误。
    }
    removeSubscriptions();
    if (deps.native) {
      try {
        await deps.native.cancel();
      } catch {
        // 忽略原生取消错误。
      }
    }
    await restoreAudioMode();
    resetSession();
  }

  return {
    start,
    stop,
    cancel,
    handleBuffer,
    getState: () => state,
  };
}
