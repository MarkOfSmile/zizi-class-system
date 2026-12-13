/**
 * 跟读练习报告内存缓存：练习不上传作业，报告只在本机当前进程内传递到报告页。
 */
import type { SpeechReport } from '../../api/types';

const reports = new Map<string, SpeechReport>();

function keyOf(assignmentId: string, sectionId: string): string {
  return `${assignmentId}:${sectionId}`;
}

/** 保存一次跟读练习的聚合报告。 */
export function setPracticeReport(
  assignmentId: string,
  sectionId: string,
  report: SpeechReport,
): void {
  reports.set(keyOf(assignmentId, sectionId), report);
}

/** 读取跟读练习报告；不存在时返回 null。 */
export function getPracticeReport(
  assignmentId: string,
  sectionId: string,
): SpeechReport | null {
  return reports.get(keyOf(assignmentId, sectionId)) ?? null;
}

/** 清理某次练习的报告。 */
export function clearPracticeReport(assignmentId: string, sectionId: string): void {
  reports.delete(keyOf(assignmentId, sectionId));
}
