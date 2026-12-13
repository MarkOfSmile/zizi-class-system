/**
 * 端侧评测共享类型。
 *
 * <p>凭证字段与后端 `/api/v1/speech/credentials` 的响应一致；原始结果字段与腾讯云
 * 口语评测（新版）实时接口一致，APP 只负责采集与上报，解析计分由服务器完成。</p>
 */

/** 评测用途：个人跟读或作业读/背。 */
export type SpeechPurpose = 'reading' | 'homework';

/** 评测凭证；mock 模式只需 `mode`。 */
export interface SpeechCredential {
  mode: 'mock' | 'tencent';
  appId?: string;
  secretId?: string;
  secretKey?: string;
  token?: string;
  expiredAt?: string;
  scoreCoeff?: number;
  engineType?: string;
  evalMode?: number;
}

/** 腾讯新版结果里的逐词项。 */
export interface SpeechRawWord {
  Word: string;
  ReferenceWord: string;
  PronAccuracy: number;
  PronFluency: number;
  MatchTag: number;
}

/** 腾讯新版实时接口的评测结果（APP 只透传，不信任其中的分数）。 */
export interface SpeechRawResult {
  SuggestedScore: number;
  PronAccuracy: number;
  PronFluency?: number;
  PronCompletion?: number;
  Words: SpeechRawWord[];
  /** 开启句子信息后腾讯返回的逐句结构；APP 只透传，不解析。 */
  SentenceInfo?: unknown[];
  /** 部分 SDK 版本使用 Sentences 字段。 */
  Sentences?: unknown[];
}

/** expo-audio 采集到的一块 PCM；16kHz/16bit/单声道，小端。 */
export interface SpeechPcmBuffer {
  data: ArrayBuffer;
}

/** 一次会话使用的 PCM 流。Hook 与命令式 API 共用。 */
export interface SpeechPcmStream {
  start(): Promise<void>;
  stop(): void;
}

/** 评测会话状态，仅供调试与测试读取。 */
export type SpeechSessionState = 'idle' | 'starting' | 'recording' | 'stopping' | 'canceling';

/** 开始一次评测会话的入参。 */
export interface SpeechStartParams {
  referenceText: string;
  credential: SpeechCredential;
  /** 模拟评测用于区分个人跟读与作业规则；原生腾讯评测忽略。 */
  purpose?: SpeechPurpose;
  /** 采集音量回调，范围 0~120（与腾讯 onVolume 一致）。 */
  onVolume?: (volume: number) => void;
}

/** `useSpeechSession` 返回的会话控制。 */
export interface SpeechSessionHook {
  isRecording: boolean;
  start: (params: SpeechStartParams) => Promise<void>;
  stop: () => Promise<SpeechRawResult>;
  cancel: () => Promise<void>;
}
