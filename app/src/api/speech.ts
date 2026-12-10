/**
 * 语音评测 API。
 *
 * <p>开发期 Expo Web 预览不连真实评测服务，返回与后端 mock 一致的确定性结果；
 * 原生 APP 始终调用真实接口。</p>
 */
import { Platform } from 'react-native';
import type { SpeechEvaluation, WordIssue } from './types';
import { uploadForm } from './upload';

export interface EvaluateSpeechInput {
  lessonId: string;
  sentenceSeq: number;
  referenceText: string;
  audioUri: string;
  audioName: string;
  mimeType: string;
}

/** 与后端 MockSpeechEvalProvider 对齐：固定 88 分；≥3 词时最长词（等长取首个）标 MISREAD。 */
export function mockSpeechEvaluation(referenceText: string): SpeechEvaluation {
  const words = referenceText.trim().split(/\s+/).filter(Boolean);
  const errorWords: WordIssue[] = [];
  if (words.length >= 3) {
    let longest = 0;
    for (let index = 1; index < words.length; index += 1) {
      if (words[index].length > words[longest].length) {
        longest = index;
      }
    }
    errorWords.push({ word: words[longest], type: 'MISREAD' });
  }
  return { score: 88, errorWords };
}

export const speechApi = {
  /** multipart 上传录音并返回分数与错词。 */
  evaluate: async (input: EvaluateSpeechInput): Promise<SpeechEvaluation> => {
    if (Platform.OS === 'web' && __DEV__) {
      return mockSpeechEvaluation(input.referenceText);
    }
    return uploadForm<SpeechEvaluation>('/api/v1/speech/evaluations', {
      fields: {
        lessonId: input.lessonId,
        sentenceSeq: input.sentenceSeq,
        referenceText: input.referenceText,
      },
      files: [
        {
          field: 'audio',
          file: {
            uri: input.audioUri,
            name: input.audioName,
            type: input.mimeType,
          },
        },
      ],
    });
  },
};
