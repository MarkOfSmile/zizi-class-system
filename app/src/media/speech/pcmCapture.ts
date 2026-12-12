/**
 * 命令式 API 使用的 PCM 采集。
 *
 * <p>`useAudioStream` 是 Hook，不能在普通函数里调用；命令式 API 直接创建同一个
 * expo-audio 原生 `AudioStream` 实例，参数与 Hook 完全一致：16kHz、单声道、int16。
 * 该模块只在 iOS 起会话时动态加载。</p>
 */
import type { AudioStreamBuffer } from 'expo-audio';
import ExpoAudioModule from 'expo-audio/build/AudioModule';
import type { SpeechPcmBuffer, SpeechPcmStream } from './types';

/** 采集参数：与腾讯评测要求一致。 */
export const SPEECH_STREAM_OPTIONS = {
  sampleRate: 16000,
  channels: 1,
  encoding: 'int16' as const,
};

/**
 * 创建并绑定 PCM 采集流；调用返回值的 `start()` 后才开始录音。
 *
 * @param onBuffer 每 100ms 左右收到一块 PCM
 */
export function createPcmCapture(
  onBuffer: (buffer: SpeechPcmBuffer) => void,
): SpeechPcmStream {
  const stream = new ExpoAudioModule.AudioStream(SPEECH_STREAM_OPTIONS);
  const subscription = stream.addListener('audioStreamBuffer', (buffer: AudioStreamBuffer) => {
    onBuffer({ data: buffer.data });
  });
  let stopped = false;

  return {
    start: () => stream.start(),
    stop: () => {
      if (stopped) {
        return;
      }
      stopped = true;
      subscription.remove();
      stream.stop();
    },
  };
}
