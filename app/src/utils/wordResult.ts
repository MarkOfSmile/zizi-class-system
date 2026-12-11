/**
 * 逐词结果与问题词格式化。
 */
import type { SpeechWordStatus, SummaryCorrection, WordIssue } from '../api/types';

/** 逐词状态颜色语义。 */
export function wordStatusTone(status: SpeechWordStatus['status']): 'success' | 'danger' {
  return status === 'CORRECT' ? 'success' : 'danger';
}

/** 问题词提示：读错/漏读。 */
export function problemText(issue: WordIssue): string {
  if (issue.type === 'MISSING') {
    return `漏读「${issue.word}」`;
  }
  if (issue.type === 'EXTRA') {
    return `多读「${issue.word}」`;
  }
  return `「${issue.word}」读错`;
}

/** 汇总纠正文案。 */
export function correctionText(correction: SummaryCorrection): string {
  if (correction.kind === 'FLAG') {
    if (correction.flag === 'NOT_JOINED') {
      return '未加入';
    }
    if (correction.flag === 'LISTEN_UNFINISHED') {
      return '听力未完成';
    }
    return '未完成';
  }
  if (correction.type === 'MISSING') {
    return `${correction.word} 漏读`;
  }
  return `${correction.word} 读错`;
}

/** 汇总行纠正文本拼接。 */
export function correctionsText(corrections: SummaryCorrection[]): string {
  if (!corrections?.length) {
    return '';
  }
  return corrections.map(correctionText).join('、');
}
