/**
 * Web 预览媒体层出口：与 `index.ts` 保持同一签名，运行时选用 `.web` 实现。
 */
export type {
  RecordedClip,
  SentenceRecorder,
  SentenceRecorderOptions,
} from './recorder.web';
export { useSentenceRecorder } from './recorder.web';
export type { DemoAudioSource, DemoAudioController } from './demoAudio.web';
export { useDemoAudio } from './demoAudio.web';
