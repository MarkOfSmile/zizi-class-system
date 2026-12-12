import { describe, expect, it } from 'vitest';
import {
  buildTimingRows,
  formatAudioSize,
  formatClock,
  toTimingPayload,
  validateTimingRows,
} from './timing';

describe('timing', () => {
  it('builds rows from sentences', () => {
    expect(buildTimingRows([
      { id: 's1', seq: 1, text: 'Hello.', startMs: 0, endMs: 400 },
    ])).toEqual([
      { sentenceId: 's1', seq: 1, text: 'Hello.', startMs: 0, endMs: 400 },
    ]);
  });

  it('validates ranges against duration', () => {
    const rows = buildTimingRows([
      { id: 's1', seq: 1, text: 'Hello.', startMs: 0, endMs: 400 },
      { id: 's2', seq: 2, text: 'World.', startMs: 500, endMs: 900 },
    ]);
    expect(validateTimingRows(rows, 1000)).toBe(true);
    expect(validateTimingRows(rows, 800)).toBe(false);
  });

  it('rejects missing or inverted times', () => {
    const rows = buildTimingRows([
      { id: 's1', seq: 1, text: 'Hello.', startMs: 400, endMs: 300 },
    ]);
    expect(validateTimingRows(rows, 1000)).toBe(false);
    expect(validateTimingRows([], 1000)).toBe(false);
  });

  it('rounds payload values', () => {
    expect(toTimingPayload([
      { sentenceId: 's1', seq: 1, text: 'Hello.', startMs: 0.4, endMs: 400.6 },
    ])).toEqual([{ sentenceId: 's1', startMs: 0, endMs: 401 }]);
  });

  it('formats clock and audio size', () => {
    expect(formatClock(65000)).toBe('01:05');
    expect(formatClock(-1)).toBe('00:00');
    expect(formatAudioSize('2097152')).toBe('2.0 MB');
    expect(formatAudioSize(null)).toBe('');
  });
});
