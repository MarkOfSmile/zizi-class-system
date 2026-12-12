/**
 * 运行时装配：把真实平台能力接到评测引擎上。
 *
 * <p>原生模块通过 `requireOptionalNativeModule` 取用：只有 iOS 构建里存在；
 * expo-audio 的采集与音频模式接口按需动态加载，避免 Web/测试环境在 import
 * 阶段就触达原生模块。</p>
 */
import { requireOptionalNativeModule } from 'expo';
import { Platform } from 'react-native';
import type { SpeechNativeModule } from './nativeTypes';
import { createSpeechSessionEngine, type SpeechSessionEngine } from './session';
import type { SpeechPcmBuffer, SpeechPcmStream } from './types';

const nativeModule = requireOptionalNativeModule<SpeechNativeModule>('ClassbuddySpeech');

/** 语音评测是否可用：iOS 且本地原生模块已随构建装入。 */
export function isSpeechSupported(): boolean {
  return Platform.OS === 'ios' && nativeModule !== null;
}

async function requestMicrophonePermission(): Promise<boolean> {
  const { requestRecordingPermissionsAsync } = await import('expo-audio');
  const permission = await requestRecordingPermissionsAsync();
  return permission.granted;
}

async function applyAudioMode(mode: {
  allowsRecording: boolean;
  playsInSilentMode: boolean;
}): Promise<void> {
  const { setAudioModeAsync } = await import('expo-audio');
  await setAudioModeAsync(mode);
}

async function createPcmStream(
  onBuffer: (buffer: SpeechPcmBuffer) => void,
): Promise<SpeechPcmStream> {
  const { createPcmCapture } = await import('./pcmCapture');
  return createPcmCapture(onBuffer);
}

/** APP 全局唯一的评测会话引擎。 */
export const speechSession: SpeechSessionEngine = createSpeechSessionEngine({
  isSupported: isSpeechSupported,
  native: nativeModule,
  requestPermission: requestMicrophonePermission,
  setAudioMode: applyAudioMode,
  createPcmStream,
  now: () => Date.now(),
});
