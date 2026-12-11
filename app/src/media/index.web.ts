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
export type { HomeworkAudioSource, HomeworkAudioController } from './homeworkAudio.web';
export { useHomeworkAudio } from './homeworkAudio.web';
export type { ImagePickResult, ImagePickSource, PickedImage } from './imagePicker.web';
export { pickImage } from './imagePicker.web';
export type { CaptureAction, CaptureResult, ViewRef } from './summaryCapture.web';
export { saveOrShareView } from './summaryCapture.web';
