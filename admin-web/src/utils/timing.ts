import type { LessonSentence, SaveTimingsRequest } from '../api/types';

export interface TimingRow {
  sentenceId: string;
  seq: number;
  text: string;
  startMs: number | null;
  endMs: number | null;
}

export function buildTimingRows(sentences: LessonSentence[]): TimingRow[] {
  return sentences.map((sentence) => ({
    sentenceId: sentence.id,
    seq: sentence.seq,
    text: sentence.text,
    startMs: sentence.startMs,
    endMs: sentence.endMs,
  }));
}

export function validateTimingRows(rows: TimingRow[], durationMs: number): boolean {
  if (rows.length === 0 || !Number.isFinite(durationMs) || durationMs <= 0) {
    return false;
  }
  return rows.every((row) => {
    if (row.startMs === null || row.endMs === null) {
      return false;
    }
    return Number.isFinite(row.startMs)
      && Number.isFinite(row.endMs)
      && row.startMs >= 0
      && row.startMs < row.endMs
      && row.endMs <= durationMs;
  });
}

export function toTimingPayload(rows: TimingRow[]): SaveTimingsRequest['timings'] {
  return rows.map((row) => ({
    sentenceId: row.sentenceId,
    startMs: Math.round(row.startMs ?? 0),
    endMs: Math.round(row.endMs ?? 0),
  }));
}

export function formatClock(ms: number): string {
  const totalSeconds = Math.max(0, Math.floor(ms / 1000));
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
}

export function formatAudioSize(size?: string | null): string {
  if (!size) {
    return '';
  }
  const bytes = Number(size);
  if (!Number.isFinite(bytes) || bytes <= 0) {
    return '';
  }
  const mb = bytes / (1024 * 1024);
  return `${mb >= 1 ? mb.toFixed(1) : mb.toFixed(2)} MB`;
}
