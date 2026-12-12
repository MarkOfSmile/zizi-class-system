/**
 * 跟读练习会话（内存态）：当前句、每句最高分与遍数、已练统计。
 *
 * <p>状态用纯 reducer 表达，便于单测；页面卸载会话即丢弃，不持久化、不请求后端。</p>
 */
import { useCallback, useEffect, useMemo, useReducer } from 'react';
import type { SpeechEvaluation, WordIssue } from '../api/types';

/** 单句最多评分次数。 */
export const MAX_ATTEMPTS = 10;
/** 单句录音上限：满 20 秒自动停止。 */
export const MAX_RECORDING_MS = 20_000;
/** 录音不足 0.5 秒按「没听清」处理，不计遍数、不上报。 */
export const MIN_RECORDING_MS = 500;
/** 端侧评测启动等待上限；超时回退到本地模拟，避免设备采集不可用时一直卡住。 */
export const SPEECH_START_TIMEOUT_MS = 6_000;

/**
 * 等待端侧评测会话启动。
 *
 * @returns 启动成功为 true；超过上限仍未启动为 false，由页面回退到本地模拟评分。
 */
export async function waitForSpeechStart(
  start: Promise<void>,
  timeoutMs = SPEECH_START_TIMEOUT_MS,
): Promise<boolean> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  try {
    return await Promise.race([
      start.then(() => true),
      new Promise<boolean>((resolve) => {
        timer = setTimeout(() => resolve(false), timeoutMs);
      }),
    ]);
  } finally {
    if (timer) {
      clearTimeout(timer);
    }
  }
}

/** 录音时长是否到达上限、需要自动停止。 */
export function shouldAutoStop(elapsedMs: number, maxMs = MAX_RECORDING_MS): boolean {
  return Number.isFinite(elapsedMs) && elapsedMs >= maxMs;
}

/** 录音是否太短，不足以送去评分。 */
export function isRecordingTooShort(durationMs: number, minMs = MIN_RECORDING_MS): boolean {
  return !Number.isFinite(durationMs) || durationMs < minMs;
}

/** 多读处数的展示文案；没有多读时返回 null。 */
export function extraCountText(extraCount: number): string | null {
  if (!Number.isFinite(extraCount) || extraCount <= 0) {
    return null;
  }
  return `有 ${Math.floor(extraCount)} 处多读`;
}

export interface PracticeSentenceResult {
  /** 该句历史最高分（0~100）。 */
  score: number;
  /** 最高分那一次评测的错词。 */
  errorWords: WordIssue[];
  /** 成功评分次数（失败不计）。 */
  attempts: number;
}

export interface PracticeSessionState {
  /** 按句子 seq 记录的成绩。 */
  results: Record<number, PracticeSentenceResult>;
  currentSeq: number;
  total: number;
}

export type PracticeSessionAction =
  | { type: 'recordSuccess'; seq: number; evaluation: SpeechEvaluation }
  | { type: 'setCurrent'; seq: number }
  | { type: 'advance' }
  | { type: 'reset'; total: number };

function normalizeTotal(total: number): number {
  if (!Number.isFinite(total)) {
    return 0;
  }
  return Math.max(0, Math.floor(total));
}

function clampSeq(seq: number, total: number): number {
  if (total <= 0) {
    return 0;
  }
  return Math.min(Math.max(1, Math.floor(seq)), total);
}

function normalizeScore(score: number): number {
  if (!Number.isFinite(score)) {
    return 0;
  }
  return Math.min(100, Math.max(0, Math.round(score)));
}

/** 初始会话：默认停在第一句。 */
export function createPracticeSessionState(total: number, startSeq = 1): PracticeSessionState {
  const normalizedTotal = normalizeTotal(total);
  return {
    results: {},
    currentSeq: normalizedTotal > 0 ? clampSeq(startSeq, normalizedTotal) : 0,
    total: normalizedTotal,
  };
}

/**
 * 下一句：顺延一句；已在最后一句时保持不变。
 */
export function nextPracticeSeq(state: PracticeSessionState): number {
  if (state.total <= 0) {
    return 0;
  }
  return Math.min(state.currentSeq + 1, state.total);
}

/** 已练句数：只要有成绩即计入。 */
export function practicedSentenceCount(results: Record<number, PracticeSentenceResult>): number {
  return Object.keys(results).length;
}

export function practiceSessionReducer(
  state: PracticeSessionState,
  action: PracticeSessionAction,
): PracticeSessionState {
  switch (action.type) {
    case 'recordSuccess': {
      const seq = Math.floor(action.seq);
      if (!Number.isInteger(seq) || seq < 1 || seq > state.total) {
        return state;
      }
      const previous = state.results[seq];
      if (previous && previous.attempts >= MAX_ATTEMPTS) {
        return state;
      }
      const score = normalizeScore(action.evaluation.score);
      const keepBest = !previous || score > previous.score;
      const nextResult: PracticeSentenceResult = {
        score: keepBest ? score : previous.score,
        errorWords: keepBest ? [...(action.evaluation.errorWords ?? [])] : previous.errorWords,
        attempts: Math.min(MAX_ATTEMPTS, (previous?.attempts ?? 0) + 1),
      };
      return {
        ...state,
        results: { ...state.results, [seq]: nextResult },
      };
    }
    case 'setCurrent': {
      const seq = clampSeq(action.seq, state.total);
      if (seq === state.currentSeq) {
        return state;
      }
      return { ...state, currentSeq: seq };
    }
    case 'advance': {
      const seq = nextPracticeSeq(state);
      if (seq === state.currentSeq) {
        return state;
      }
      return { ...state, currentSeq: seq };
    }
    case 'reset': {
      const total = normalizeTotal(action.total);
      if (total === state.total) {
        return state;
      }
      return createPracticeSessionState(total);
    }
    default:
      return state;
  }
}

export interface PracticeSession {
  results: Record<number, PracticeSentenceResult>;
  currentSeq: number;
  total: number;
  /** 当前句成绩（未练过为 undefined）。 */
  currentResult: PracticeSentenceResult | undefined;
  /** 已练句数。 */
  practicedCount: number;
  /** 是否还有下一句可切。 */
  canAdvance: boolean;
  recordSuccess: (seq: number, evaluation: SpeechEvaluation) => void;
  setCurrent: (seq: number) => void;
  advance: () => void;
}

/**
 * 练习会话 Hook：total 变化（课文加载完成）时重置并停在第 1 句。
 *
 * <p>同一 total 下重复渲染或数据刷新不会清掉已有成绩。</p>
 */
export function usePracticeSession(total: number): PracticeSession {
  const [state, dispatch] = useReducer(
    practiceSessionReducer,
    total,
    createPracticeSessionState,
  );

  useEffect(() => {
    dispatch({ type: 'reset', total });
  }, [total]);

  const recordSuccess = useCallback((seq: number, evaluation: SpeechEvaluation) => {
    dispatch({ type: 'recordSuccess', seq, evaluation });
  }, []);

  const setCurrent = useCallback((seq: number) => {
    dispatch({ type: 'setCurrent', seq });
  }, []);

  const advance = useCallback(() => {
    dispatch({ type: 'advance' });
  }, []);

  const practicedCount = useMemo(() => practicedSentenceCount(state.results), [state.results]);

  return {
    results: state.results,
    currentSeq: state.currentSeq,
    total: state.total,
    currentResult: state.results[state.currentSeq],
    practicedCount,
    canAdvance: state.total > 0 && state.currentSeq < state.total,
    recordSuccess,
    setCurrent,
    advance,
  };
}
