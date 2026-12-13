/**
 * 人物作业语音相关纯函数：参考文本、自动提交时长、跟读报告聚合与倒计时。
 */
import type {
  AssignmentSection,
  AssignmentSentence,
  SpeechReport,
  SpeechSentenceReport,
  SpeechWordReport,
} from '../api/types';

/** 自动提交在范读时长后追加的缓冲（毫秒）。 */
export const AUTO_SUBMIT_BUFFER_MS = 2_000;

/**
 * 整段朗读/背诵的参考文本：逐句文本按句序连接；没有句子时用板块原文。
 */
export function buildSectionReferenceText(
  section: Pick<AssignmentSection, 'sentences' | 'text'>,
): string {
  const sentences = [...(section.sentences ?? [])]
    .sort((left, right) => left.seq - right.seq)
    .map((sentence) => sentence.text?.trim() ?? '')
    .filter(Boolean);
  if (sentences.length > 0) {
    return sentences.join(' ').trim();
  }
  return (section.text ?? '').trim();
}

/** 逐句跟读的参考文本。 */
export function buildSentenceReferenceText(sentence: Pick<AssignmentSentence, 'text'>): string {
  return (sentence.text ?? '').trim();
}

/**
 * 整段自动提交倒计时：有有效音频时长时为时长 + 2 秒；否则不可用。
 *
 * @param audioDurationMs 板块音频时长（毫秒）
 * @returns 倒计时毫秒数；无音频返回 null
 */
export function autoSubmitDelayMs(audioDurationMs?: number | null): number | null {
  if (!Number.isFinite(audioDurationMs) || (audioDurationMs as number) <= 0) {
    return null;
  }
  return Math.round(audioDurationMs as number) + AUTO_SUBMIT_BUFFER_MS;
}

/**
 * 逐句自动提交倒计时：句子有起止时间且结束大于开始时为时长 + 2 秒。
 */
export function sentenceAutoSubmitDelayMs(
  startMs?: number | null,
  endMs?: number | null,
): number | null {
  if (
    !Number.isFinite(startMs)
    || !Number.isFinite(endMs)
    || (endMs as number) <= (startMs as number)
  ) {
    return null;
  }
  return Math.round((endMs as number) - (startMs as number)) + AUTO_SUBMIT_BUFFER_MS;
}

function average(values: (number | null | undefined)[]): number | null {
  const numbers = values.filter(
    (value): value is number => typeof value === 'number' && Number.isFinite(value),
  );
  if (numbers.length === 0) {
    return null;
  }
  return Math.round(numbers.reduce((sum, value) => sum + value, 0) / numbers.length);
}

/**
 * 合并多次逐句评测为本轮跟读报告：分数取平均，逐句按句序去重，逐词合并。
 *
 * @param reports 每次逐句评测返回的完整报告
 * @returns 聚合报告；没有有效报告时返回 null
 */
export function aggregatePracticeReport(reports: SpeechReport[]): SpeechReport | null {
  const valid = (reports ?? []).filter(
    (report): report is SpeechReport =>
      report != null && typeof report === 'object' && Number.isFinite(report.score),
  );
  if (valid.length === 0) {
    return null;
  }
  const sentences = new Map<number, SpeechSentenceReport>();
  const words: SpeechWordReport[] = [];
  valid.forEach((report) => {
    (report.sentences ?? []).forEach((sentence) => {
      sentences.set(sentence.seq, sentence);
    });
    words.push(...(report.words ?? []));
  });
  return {
    score: average(valid.map((report) => report.score)) ?? 0,
    accuracy: average(valid.map((report) => report.accuracy)),
    fluency: average(valid.map((report) => report.fluency)),
    completion: average(valid.map((report) => report.completion)),
    sentences: [...sentences.values()].sort((left, right) => left.seq - right.seq),
    words,
  };
}

/** 倒计时展示：秒数取整并格式化为 mm:ss。 */
export function countdownText(seconds: number): string {
  const total = Number.isFinite(seconds) ? Math.max(0, Math.floor(seconds)) : 0;
  const minutes = Math.floor(total / 60);
  const rest = total % 60;
  return `${String(minutes).padStart(2, '0')}:${String(rest).padStart(2, '0')}`;
}
