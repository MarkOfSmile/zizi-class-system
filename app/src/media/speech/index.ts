/**
 * APP 端侧评测层出口。
 *
 * <p>页面推荐两种用法：iOS 上用 `useSpeechSession` Hook（可直接拿 `isRecording`），
 * 或按凭证模式选择：默认 `tencent` 在 iOS 上调 `startSpeechSession` / `stopSpeechSession`；
 * `mock` 凭证只由自动化测试 profile 返回，用于测试模拟评测分支。</p>
 */
import { speechSession } from './runtime';
import type { SpeechRawResult, SpeechStartParams } from './types';

export type {
  SpeechCredential,
  SpeechPcmBuffer,
  SpeechPcmStream,
  SpeechPurpose,
  SpeechRawResult,
  SpeechRawWord,
  SpeechSessionHook,
  SpeechSessionState,
  SpeechStartParams,
} from './types';
export { clearSpeechCredentialCache, getSpeechCredential, isCredentialComplete } from './credentials';
export { isSpeechSupported } from './runtime';
export { useSpeechSession } from './useSpeechSession';
export { buildMockResult, splitReferenceWords } from './mock';
export {
  isSpeechCanceled,
  SPEECH_CANCELED_CODE,
  SpeechError,
  speechErrorMessage,
} from './errors';
export type { SpeechErrorKind } from './errors';

/**
 * 开始一次评测会话并开始采集 PCM。
 *
 * @throws 非 iOS/原生模块缺失时抛「当前设备暂不支持朗读评测」。
 */
export async function startSpeechSession(params: SpeechStartParams): Promise<void> {
  await speechSession.start(params);
}

/** 停止采集并返回腾讯新版原始结果（或 mock 结果）；页面随后上报服务器解析。 */
export async function stopSpeechSession(): Promise<SpeechRawResult> {
  return speechSession.stop();
}

/** 取消会话并丢弃本次录音。 */
export async function cancelSpeechSession(): Promise<void> {
  await speechSession.cancel();
}
