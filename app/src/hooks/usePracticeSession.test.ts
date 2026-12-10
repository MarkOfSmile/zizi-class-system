import type { WordIssue } from '../api/types';
import {
  MAX_ATTEMPTS,
  createPracticeSessionState,
  nextPracticeSeq,
  practicedSentenceCount,
  practiceSessionReducer,
  type PracticeSessionState,
} from './usePracticeSession';

const MISREAD = { word: 'ruler', type: 'MISREAD' as const };
const EXTRA = { word: 'a', type: 'EXTRA' as const };

function record(
  state: PracticeSessionState,
  seq: number,
  score: number,
  errorWords: WordIssue[] = [MISREAD],
): PracticeSessionState {
  return practiceSessionReducer(state, {
    type: 'recordSuccess',
    seq,
    evaluation: { score, errorWords },
  });
}

describe('practiceSessionReducer', () => {
  it('keeps the highest score and its error words across attempts', () => {
    let state = createPracticeSessionState(3);
    state = record(state, 1, 72, [MISREAD]);
    state = record(state, 1, 88, [EXTRA]);
    state = record(state, 1, 60, [MISREAD]);

    expect(state.results[1]).toEqual({
      score: 88,
      errorWords: [EXTRA],
      attempts: 3,
    });
  });

  it('accumulates attempts and locks at the attempt limit', () => {
    let state = createPracticeSessionState(1);
    for (let index = 0; index < MAX_ATTEMPTS; index += 1) {
      state = record(state, 1, 70 + index);
    }
    expect(state.results[1].attempts).toBe(MAX_ATTEMPTS);
    expect(state.results[1].score).toBe(79);

    state = record(state, 1, 100);
    expect(state.results[1]).toEqual({ score: 79, errorWords: [MISREAD], attempts: MAX_ATTEMPTS });
  });

  it('advances the current sentence from the first to the next', () => {
    let state = createPracticeSessionState(5);
    state = record(state, 1, 90);

    state = practiceSessionReducer(state, { type: 'advance' });
    expect(state.currentSeq).toBe(2);

    state = practiceSessionReducer(state, { type: 'setCurrent', seq: 4 });
    state = practiceSessionReducer(state, { type: 'advance' });
    expect(state.currentSeq).toBe(5);
  });

  it('does not advance past the last sentence or before the first', () => {
    let state = createPracticeSessionState(2);
    state = practiceSessionReducer(state, { type: 'setCurrent', seq: 2 });
    state = practiceSessionReducer(state, { type: 'advance' });
    expect(state.currentSeq).toBe(2);

    state = practiceSessionReducer(state, { type: 'setCurrent', seq: 0 });
    expect(state.currentSeq).toBe(1);
    state = practiceSessionReducer(state, { type: 'setCurrent', seq: 99 });
    expect(state.currentSeq).toBe(2);
  });

  it('counts practiced sentences only once and sorts nothing implicitly', () => {
    let state = createPracticeSessionState(4);
    state = record(state, 1, 80);
    state = record(state, 3, 90);
    state = record(state, 1, 95);

    expect(practicedSentenceCount(state.results)).toBe(2);
  });

  it('ignores out-of-range sentences', () => {
    const state = createPracticeSessionState(2);
    expect(record(state, 0, 80)).toBe(state);
    expect(record(state, 3, 80)).toBe(state);
  });

  it('nextPracticeSeq stays put when total is empty', () => {
    expect(nextPracticeSeq(createPracticeSessionState(0))).toBe(0);
  });

  it('reset only rebuilds when the total changes', () => {
    const state = record(createPracticeSessionState(2), 1, 80);
    expect(practiceSessionReducer(state, { type: 'reset', total: 2 })).toBe(state);

    const reset = practiceSessionReducer(state, { type: 'reset', total: 3 });
    expect(reset.total).toBe(3);
    expect(reset.results).toEqual({});
    expect(reset.currentSeq).toBe(1);
  });
});
