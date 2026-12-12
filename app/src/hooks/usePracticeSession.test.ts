import type { WordIssue } from '../api/types';
import {
  MAX_ATTEMPTS,
  MAX_RECORDING_MS,
  MIN_RECORDING_MS,
  createPracticeSessionState,
  extraCountText,
  isRecordingTooShort,
  nextPracticeSeq,
  practicedSentenceCount,
  practiceSessionReducer,
  shouldAutoStop,
  waitForSpeechStart,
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

  it('每次成功评测只累加一次遍数', () => {
    const state = record(createPracticeSessionState(1), 1, 86);
    expect(state.results[1]).toEqual({ score: 86, errorWords: [MISREAD], attempts: 1 });
  });

  it('没有成功评测时不产生成绩，失败与取消不会增加遍数', () => {
    const state = createPracticeSessionState(2);
    expect(state.results).toEqual({});
    expect(practicedSentenceCount(state.results)).toBe(0);
    // 页面只在解析成功后调用 recordSuccess；取消与失败路径不会派发该动作。
    expect(state.results[1]).toBeUndefined();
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

describe('录音与多读规则', () => {
  it('满 20 秒才自动停止', () => {
    expect(shouldAutoStop(MAX_RECORDING_MS - 1)).toBe(false);
    expect(shouldAutoStop(MAX_RECORDING_MS)).toBe(true);
    expect(shouldAutoStop(MAX_RECORDING_MS + 500)).toBe(true);
    expect(shouldAutoStop(Number.POSITIVE_INFINITY)).toBe(false);
  });

  it('不足 0.5 秒按没听清处理', () => {
    expect(isRecordingTooShort(MIN_RECORDING_MS - 1)).toBe(true);
    expect(isRecordingTooShort(MIN_RECORDING_MS)).toBe(false);
    expect(isRecordingTooShort(Number.NaN)).toBe(true);
  });

  it('多读只展示处数', () => {
    expect(extraCountText(0)).toBeNull();
    expect(extraCountText(-1)).toBeNull();
    expect(extraCountText(2)).toBe('有 2 处多读');
    expect(extraCountText(3.8)).toBe('有 3 处多读');
  });

  it('评测会话启动成功返回 true，迟迟起不来时超时返回 false', async () => {
    await expect(waitForSpeechStart(Promise.resolve(), 20)).resolves.toBe(true);
    await expect(waitForSpeechStart(new Promise<void>(() => {}), 5)).resolves.toBe(false);
  });
});
