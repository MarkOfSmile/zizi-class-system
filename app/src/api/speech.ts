/**
 * 语音评测 API。
 *
 * <p>录音不再上传服务器：APP 取评测凭证后在本机完成评测，再把腾讯新版原始结果
 * 交给服务器解析。这里只保留凭证与结果解析两个接口。</p>
 */
import { isSpeechCanceled, SpeechError, speechErrorMessage } from '../media/speech/errors';
import type { SpeechCredential } from '../media/speech/types';
import { ApiError, request } from './client';
import type { SpeechReport, WordIssue } from './types';

export type { SpeechCredential } from '../media/speech/types';

/** 设备不支持评测时的提示。 */
export const SPEECH_UNSUPPORTED_MESSAGE = '当前设备暂不支持朗读评测';
/** 评测服务不可用时的提示。 */
export const SPEECH_UNAVAILABLE_MESSAGE = '评分服务暂时不可用，请重试';
/** 录音太短或没有识别到有效语音时的提示。 */
export const SPEECH_NO_SPEECH_MESSAGE = '没听清，再试一次';

/** 个人跟读结果解析的响应。 */
export interface ReadingParseResult {
  score: number;
  extraCount: number;
  errorWords: WordIssue[];
  /** 完整报告；后端未返回时为空。 */
  report?: SpeechReport | null;
}

/** 申请评测凭证；本地开发与联调返回真实 STS 临时凭证，mock 仅自动化测试 profile 返回。 */
export async function fetchSpeechCredential(): Promise<SpeechCredential> {
  return request<SpeechCredential>('/api/v1/speech/credentials', { method: 'POST' });
}

/** 上报一次个人跟读的原始结果，由服务器解析分数、错词与多读处数。 */
export async function parseReadingResult(
  referenceText: string,
  result: unknown,
): Promise<ReadingParseResult> {
  return request<ReadingParseResult>('/api/v1/speech/results', {
    method: 'POST',
    body: { referenceText, result },
  });
}

/**
 * 把一次评测失败转成页面提示。
 *
 * @returns 提示文案；`null` 表示用户主动取消，不提示、不计遍数。
 */
export function speechAttemptErrorMessage(error: unknown): string | null {
  if (isSpeechCanceled(error)) {
    return null;
  }
  if (error instanceof SpeechError) {
    return speechErrorMessage(error);
  }
  if (error instanceof ApiError && error.code === '18003') {
    return SPEECH_NO_SPEECH_MESSAGE;
  }
  return SPEECH_UNAVAILABLE_MESSAGE;
}
