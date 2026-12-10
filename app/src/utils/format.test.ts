import { formatDateTime } from './format';

describe('formatDateTime', () => {
  it('formats iso string to minute precision', () => {
    expect(formatDateTime('2026-12-09T10:05:00')).toBe('2026-12-09 10:05');
  });

  it('returns empty string for empty input', () => {
    expect(formatDateTime()).toBe('');
  });

  it('returns raw value when unparsable', () => {
    expect(formatDateTime('not-a-date')).toBe('not-a-date');
  });
});
