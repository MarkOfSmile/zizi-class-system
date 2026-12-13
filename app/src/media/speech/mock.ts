/**
 * 模拟评测。
 *
 * <p>仅供自动化测试与开发期 Web 预览，不作为本地联调或验收结果。生成与腾讯新版实时
 * 接口同结构的结果再交给页面/服务器：个人跟读固定 88 分、参考词不少于 3 个时最长词
 * 读错；作业按录音时长，不足 2.5 秒全对、否则最长词读错。读错用低于服务器阈值 60
 * 的单词准确度表达。</p>
 */
import type { SpeechPurpose, SpeechRawResult, SpeechRawWord } from './types';

/** 模拟评测总分。 */
const MOCK_SCORE = 88;
/** 正常词的单词准确度。 */
const MOCK_WORD_ACCURACY = 88;
/** 读错词的单词准确度；低于服务器读错阈值 60。 */
const MOCK_MISREAD_ACCURACY = 50;
/** 作业录音不足该时长视为全对。 */
const HOMEWORK_ALL_CORRECT_MS = 2500;

/** 把参考文本切成词，保持原大小写与顺序。 */
export function splitReferenceWords(referenceText: string): string[] {
  return referenceText.trim().split(/\s+/).filter(Boolean);
}

/** 找最长词（等长取第一个）。 */
function longestWordIndex(words: string[]): number {
  let longest = 0;
  for (let index = 1; index < words.length; index += 1) {
    if (words[index].length > words[longest].length) {
      longest = index;
    }
  }
  return longest;
}

/**
 * 生成模拟评测结果。
 *
 * @param referenceText 参考文本（英文句子）
 * @param durationMs    录音时长（毫秒）
 * @param purpose       个人跟读或作业
 */
export function buildMockResult(
  referenceText: string,
  durationMs: number,
  purpose: SpeechPurpose,
): SpeechRawResult {
  const words = splitReferenceWords(referenceText);
  const shouldMiss = words.length > 0
    && (purpose === 'reading'
      ? words.length >= 3
      : durationMs >= HOMEWORK_ALL_CORRECT_MS);
  const missIndex = shouldMiss ? longestWordIndex(words) : -1;

  const rawWords: SpeechRawWord[] = words.map((word, index) => {
    const accuracy = index === missIndex ? MOCK_MISREAD_ACCURACY : MOCK_WORD_ACCURACY;
    return {
      Word: word,
      ReferenceWord: `${word}_${index + 1}`,
      PronAccuracy: accuracy,
      PronFluency: accuracy,
      MatchTag: 0,
    };
  });

  return {
    SuggestedScore: MOCK_SCORE,
    PronAccuracy: MOCK_SCORE,
    PronFluency: MOCK_SCORE,
    PronCompletion: 100,
    Words: rawWords,
  };
}
