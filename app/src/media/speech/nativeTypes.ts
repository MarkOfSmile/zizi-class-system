/**
 * 本地原生模块 `ClassbuddySpeech` 的类型声明。
 *
 * <p>模块只在 iOS 构建中存在；JS 侧通过 `requireOptionalNativeModule` 取用，
 * 缺失时返回 null，由端侧评测层降级。</p>
 */
import type { EventSubscription } from 'expo';

/** `start` 传入原生模块的评测参数。 */
export interface SpeechNativeStartConfig {
  appId: string;
  secretId: string;
  secretKey: string;
  token: string;
  refText: string;
  engineType: string;
  evalMode: number;
  scoreCoeff: number;
  vadInterval: number;
  vadVolume: number;
  connectTimeout: number;
}

/** 原生模块导出的方法与事件。 */
export interface SpeechNativeModule {
  start(config: SpeechNativeStartConfig): Promise<void>;
  feed(base64Pcm: string): void;
  stop(): Promise<void>;
  cancel(): Promise<void>;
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
}
