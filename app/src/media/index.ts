/**
 * 媒体层类型出口。
 *
 * <p>运行时由 Metro 按平台选择 `.native.ts` / `.web.ts`；本文件仅供 TypeScript
 * 解析统一签名，原生实现作为类型基准。</p>
 */
export type {
  RecordedClip,
  SentenceRecorder,
  SentenceRecorderOptions,
} from './recorder.native';
export { useSentenceRecorder } from './recorder.native';
export type { DemoAudioSource, DemoAudioController } from './demoAudio.native';
export { useDemoAudio } from './demoAudio.native';
export type { HomeworkAudioSource, HomeworkAudioController } from './homeworkAudio.native';
export { useHomeworkAudio } from './homeworkAudio.native';
export type {
  ImagePickResult,
  ImagePickSource,
  PickedImage,
} from './imagePicker.native';
export { pickImage } from './imagePicker.native';
export type { CaptureAction, CaptureResult, ViewRef } from './summaryCapture.native';
export { saveOrShareView } from './summaryCapture.native';
