import type { EventSubscription } from 'expo';
import { isSpeechCanceled, SpeechError } from './errors';
import type {
  SpeechNativeModule,
  SpeechNativeStartConfig,
} from './nativeTypes';
import { createSpeechSessionEngine, type SpeechSessionDeps } from './session';
import type {
  SpeechCredential,
  SpeechPcmStream,
  SpeechRawResult,
} from './types';

const RAW_RESULT: SpeechRawResult = {
  SuggestedScore: 91,
  PronAccuracy: 90,
  PronFluency: 89,
  PronCompletion: 100,
  Words: [
    { Word: 'I', ReferenceWord: 'I_1', PronAccuracy: 95, PronFluency: 94, MatchTag: 0 },
    { Word: 'like', ReferenceWord: 'like_2', PronAccuracy: 88, PronFluency: 87, MatchTag: 0 },
    { Word: 'apples', ReferenceWord: 'apples_3', PronAccuracy: 82, PronFluency: 80, MatchTag: 0 },
  ],
};

const TENCENT_CREDENTIAL: SpeechCredential = {
  mode: 'tencent',
  appId: 'app',
  secretId: 'secret-id',
  secretKey: 'secret-key',
  token: 'token',
  engineType: '16k_en',
  evalMode: 1,
  scoreCoeff: 1.2,
};

const MOCK_CREDENTIAL: SpeechCredential = { mode: 'mock' };

type Listener = (payload?: unknown) => void;

/** 假原生模块：记录调用并允许测试手动发出结果/错误。 */
class FakeNative implements SpeechNativeModule {
  readonly start = jest.fn(async (_config: SpeechNativeStartConfig) => {});
  readonly feed = jest.fn((_base64Pcm: string) => {});
  readonly cancel = jest.fn(async () => {});

  nextResultText: string | null = JSON.stringify(RAW_RESULT);
  nextError: { code: number; message: string } | null = null;
  stopResolves = true;

  readonly stop = jest.fn(async () => {
    if (this.nextError) {
      this.emit('onSpeechError', this.nextError);
      this.nextError = null;
    } else if (this.nextResultText !== null) {
      this.emit('onSpeechResult', { result: this.nextResultText });
      this.nextResultText = null;
    }
    this.emit('onSpeechFinish');
    if (!this.stopResolves) {
      await new Promise<void>(() => {});
    }
  });

  private listeners = new Map<string, Listener[]>();

  addListener(
    event: 'onSpeechResult',
    listener: (payload: { result: string }) => void,
  ): EventSubscription;
  addListener(
    event: 'onSpeechError',
    listener: (payload: { code: number; message: string }) => void,
  ): EventSubscription;
  addListener(event: 'onSpeechFinish', listener: () => void): EventSubscription;
  addListener(
    event: 'onSpeechLog',
    listener: (payload: { message: string; level: number }) => void,
  ): EventSubscription;
  addListener(event: string, listener: (...args: never[]) => void): EventSubscription {
    const stored = listener as unknown as Listener;
    const list = this.listeners.get(event) ?? [];
    list.push(stored);
    this.listeners.set(event, list);
    return {
      remove: () => {
        const index = list.indexOf(stored);
        if (index >= 0) {
          list.splice(index, 1);
        }
      },
    };
  }

  private emit(event: string, payload?: unknown): void {
    this.listeners.get(event)?.slice().forEach((listener) => listener(payload));
  }
}

function createStream(): { stream: SpeechPcmStream; start: jest.Mock; stop: jest.Mock } {
  const start = jest.fn(async () => {});
  const stop = jest.fn(() => {});
  return { stream: { start, stop }, start, stop };
}

function setup(overrides: Partial<SpeechSessionDeps> = {}) {
  const native = new FakeNative();
  const fakeStream = createStream();
  let clock = 0;
  const setAudioMode = jest.fn(async (_mode: {
    allowsRecording: boolean;
    playsInSilentMode: boolean;
  }) => {});
  const requestPermission = jest.fn(async () => true);
  const engine = createSpeechSessionEngine({
    isSupported: () => true,
    native,
    requestPermission,
    setAudioMode,
    createPcmStream: jest.fn(() => fakeStream.stream),
    now: () => clock,
    stopTimeoutMs: 30,
    ...overrides,
  });
  return {
    engine,
    native,
    fakeStream,
    setAudioMode,
    requestPermission,
    advance: (ms: number) => {
      clock += ms;
    },
  };
}

function pcmBuffer(sample = 1200): { data: ArrayBuffer } {
  return { data: new Int16Array(1600).fill(sample).buffer };
}

describe('SpeechSessionEngine', () => {
  it('腾讯模式：开始、送音频、停止并返回原始结果', async () => {
    const { engine, native, fakeStream, setAudioMode, advance } = setup();

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });

    expect(native.start).toHaveBeenCalledWith(expect.objectContaining({
      appId: 'app',
      secretId: 'secret-id',
      secretKey: 'secret-key',
      token: 'token',
      refText: 'I like apples',
      engineType: '16k_en',
      evalMode: 1,
      scoreCoeff: 1.2,
    }));
    expect(fakeStream.start).toHaveBeenCalledTimes(1);
    expect(engine.getState()).toBe('recording');

    engine.handleBuffer(pcmBuffer());
    expect(native.feed).toHaveBeenCalledTimes(1);
    expect(native.feed.mock.calls[0][0]).not.toBe('');

    advance(1000);
    await expect(engine.stop()).resolves.toEqual(RAW_RESULT);
    expect(native.stop).toHaveBeenCalledTimes(1);
    expect(engine.getState()).toBe('idle');
    expect(setAudioMode.mock.calls[0][0]).toEqual({
      allowsRecording: true,
      playsInSilentMode: true,
    });
    expect(setAudioMode.mock.calls[1][0]).toEqual({
      allowsRecording: false,
      playsInSilentMode: true,
    });
  });

  it('腾讯模式：从实时消息的 result 字段取出评测结果', async () => {
    const { engine, native, advance } = setup();
    native.nextResultText = JSON.stringify({
      code: 0,
      message: 'success',
      final: 1,
      result: JSON.stringify(RAW_RESULT),
    });

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(1000);

    await expect(engine.stop()).resolves.toEqual(RAW_RESULT);
  });

  it('腾讯模式：result 已是对象时同样取出评测结果', async () => {
    const { engine, native, advance } = setup();
    native.nextResultText = JSON.stringify({
      code: 0,
      final: 1,
      result: RAW_RESULT,
    });

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(1000);

    await expect(engine.stop()).resolves.toEqual(RAW_RESULT);
  });

  it('腾讯模式：消息业务码非 0 时抛出服务错误', async () => {
    const { engine, native, advance } = setup();
    native.nextResultText = JSON.stringify({ code: 4003, message: '鉴权失败', final: 1 });

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(1000);

    await expect(engine.stop()).rejects.toMatchObject({
      kind: 'service',
      code: 4003,
      message: '鉴权失败',
    });
  });

  it('模拟模式：按录音时长生成结果，不调用原生模块', async () => {
    const { engine, native, advance } = setup({ native: null });

    await engine.start({
      referenceText: 'I like apples',
      credential: MOCK_CREDENTIAL,
      purpose: 'homework',
    });
    advance(1000);

    const result = await engine.stop();
    expect(result.SuggestedScore).toBe(88);
    expect(result.Words.every((word) => word.PronAccuracy === 88)).toBe(true);
    expect(native.start).not.toHaveBeenCalled();
    expect(native.feed).not.toHaveBeenCalled();
  });

  it('录音不足 0.5 秒按没听清处理并清理会话', async () => {
    const { engine, native, setAudioMode, advance } = setup();

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(200);

    await expect(engine.stop()).rejects.toMatchObject({ kind: 'no-speech' });
    expect(native.cancel).toHaveBeenCalledTimes(1);
    expect(engine.getState()).toBe('idle');
    expect(setAudioMode).toHaveBeenLastCalledWith({
      allowsRecording: false,
      playsInSilentMode: true,
    });
  });

  it('非 iOS/原生模块不可用时提示暂不支持', async () => {
    const { engine, requestPermission } = setup({ isSupported: () => false });

    await expect(engine.start({
      referenceText: 'hello',
      credential: MOCK_CREDENTIAL,
    })).rejects.toMatchObject({ kind: 'unsupported' });
    expect(requestPermission).not.toHaveBeenCalled();
  });

  it('麦克风权限被拒时不启动采集', async () => {
    const requestPermission = jest.fn(async () => false);
    const { engine, native, fakeStream, setAudioMode } = setup({ requestPermission });

    await expect(engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    })).rejects.toMatchObject({ kind: 'permission' });

    expect(requestPermission).toHaveBeenCalledTimes(1);
    expect(native.start).not.toHaveBeenCalled();
    expect(fakeStream.start).not.toHaveBeenCalled();
    expect(setAudioMode).not.toHaveBeenCalled();
    expect(engine.getState()).toBe('idle');
  });

  it('腾讯模式凭证缺字段时直接拒绝', async () => {
    const { engine, native } = setup();

    await expect(engine.start({
      referenceText: 'I like apples',
      credential: { ...TENCENT_CREDENTIAL, secretKey: '' },
    })).rejects.toMatchObject({ kind: 'service' });
    expect(native.start).not.toHaveBeenCalled();
  });

  it('原生错误映射为服务不可用', async () => {
    const { engine, native, advance } = setup();
    native.nextResultText = null;
    native.nextError = { code: 2006, message: '服务异常' };

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(1000);

    await expect(engine.stop()).rejects.toMatchObject({
      kind: 'service',
      code: 2006,
      message: '服务异常',
    });
    expect(engine.getState()).toBe('idle');
  });

  it('取消会停止采集、取消原生会话并恢复音频模式', async () => {
    const { engine, native, fakeStream, setAudioMode } = setup();

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    await engine.cancel();

    expect(fakeStream.stop).toHaveBeenCalledTimes(1);
    expect(native.cancel).toHaveBeenCalledTimes(1);
    expect(setAudioMode).toHaveBeenLastCalledWith({
      allowsRecording: false,
      playsInSilentMode: true,
    });
    expect(engine.getState()).toBe('idle');
    await expect(engine.stop()).rejects.toMatchObject({ kind: 'session' });
  });

  it('停止后 15 秒（测试注入 30ms）无结果按不可用处理', async () => {
    const { engine, native, advance } = setup();
    native.stopResolves = false;

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(1000);

    await expect(engine.stop()).rejects.toMatchObject({
      kind: 'service',
      message: '评测超时',
    });
    expect(native.cancel).toHaveBeenCalledTimes(1);
    expect(engine.getState()).toBe('idle');
  });

  it('结果不是合法 JSON 时提示服务不可用', async () => {
    const { engine, native, advance } = setup();
    native.nextResultText = 'not-json';

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(1000);

    await expect(engine.stop()).rejects.toMatchObject({ kind: 'service' });
  });

  it('腾讯取消错误按取消处理', async () => {
    const { engine, native, advance } = setup();
    native.nextResultText = null;
    native.nextError = { code: 2005, message: 'canceled' };

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    });
    advance(1000);

    const error = await engine.stop().catch((caught: unknown) => caught);
    expect(error).toBeInstanceOf(SpeechError);
    expect(isSpeechCanceled(error)).toBe(true);
  });

  it('重复开始被拒绝', async () => {
    const { engine } = setup();
    const params = {
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
    };

    await engine.start(params);
    await expect(engine.start(params)).rejects.toMatchObject({ kind: 'session' });
  });

  it('采集音量回调在 0~120 之间', async () => {
    const { engine, advance } = setup();
    const onVolume = jest.fn();

    await engine.start({
      referenceText: 'I like apples',
      credential: TENCENT_CREDENTIAL,
      onVolume,
    });
    engine.handleBuffer(pcmBuffer(12000));
    advance(1000);

    expect(onVolume).toHaveBeenCalled();
    const volume = onVolume.mock.calls[0][0] as number;
    expect(volume).toBeGreaterThanOrEqual(0);
    expect(volume).toBeLessThanOrEqual(120);
  });
});
