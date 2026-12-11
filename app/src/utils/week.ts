/**
 * 自然周工具：周一至周日范围与展示文案。
 */

/** 解析后端 LocalDate（YYYY-MM-DD）为本地日期，避免 UTC 偏移。 */
export function parseDate(value: string): Date {
  const [year, month, day] = value.split('-').map((part) => Number(part));
  return new Date(year, (month || 1) - 1, day || 1);
}

/** 日期格式化为 M月d日。 */
export function formatMonthDay(value: string): string {
  const date = parseDate(value);
  return `${date.getMonth() + 1}月${date.getDate()}日`;
}

/** 周范围文案：11月30日 - 12月6日。 */
export function formatWeekRange(weekStart: string, weekEnd: string): string {
  return `${formatMonthDay(weekStart)} - ${formatMonthDay(weekEnd)}`;
}

/** 周汇总状态文案。 */
export function summaryStatusText(status: number): string {
  return status === 1 ? '已定稿' : '更新中';
}

/** 汇总单元格文案：✓ / × / —。 */
export function summaryCellText(status: number): string {
  if (status === 1) {
    return '✓';
  }
  if (status === 0) {
    return '×';
  }
  return '—';
}

/** 提交状态文案。 */
export function taskStatusText(status: number): string {
  if (status === 2) {
    return '已提交';
  }
  if (status === 1) {
    return '进行中';
  }
  return '未开始';
}

/** 写任务状态文案。 */
export function writingStatusText(status: number): string {
  if (status === 1) {
    return '待批改';
  }
  if (status === 2) {
    return '已通过';
  }
  if (status === 3) {
    return '未通过';
  }
  return '未提交';
}
