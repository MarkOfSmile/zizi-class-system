import {
  formatWeekRange,
  summaryCellText,
  summaryStatusText,
  taskStatusText,
  writingStatusText,
} from './week';

describe('week utils', () => {
  it('formats week range across months', () => {
    expect(formatWeekRange('2026-11-30', '2026-12-06')).toBe('11月30日 - 12月6日');
  });

  it('formats week range within a month', () => {
    expect(formatWeekRange('2026-12-07', '2026-12-13')).toBe('12月7日 - 12月13日');
  });

  it('maps summary status text', () => {
    expect(summaryStatusText(1)).toBe('已定稿');
    expect(summaryStatusText(0)).toBe('更新中');
  });

  it('maps summary cell text', () => {
    expect(summaryCellText(1)).toBe('✓');
    expect(summaryCellText(0)).toBe('×');
    expect(summaryCellText(2)).toBe('—');
  });

  it('maps task and writing status text', () => {
    expect(taskStatusText(2)).toBe('已提交');
    expect(taskStatusText(1)).toBe('进行中');
    expect(taskStatusText(0)).toBe('未开始');
    expect(writingStatusText(0)).toBe('未提交');
    expect(writingStatusText(1)).toBe('待批改');
    expect(writingStatusText(2)).toBe('已通过');
    expect(writingStatusText(3)).toBe('未通过');
  });
});
