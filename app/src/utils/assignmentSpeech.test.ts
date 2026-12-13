import {
  aggregatePracticeReport,
  autoSubmitDelayMs,
  buildSectionReferenceText,
  countdownText,
  sentenceAutoSubmitDelayMs,
} from './assignmentSpeech';
import type { SpeechReport } from '../api/types';

function report(score: number, seq: number, text: string): SpeechReport {
  return {
    score,
    accuracy: score,
    fluency: score + 2,
    completion: null,
    sentences: [
      {
        seq,
        text,
        score,
        accuracy: score,
        fluency: score + 2,
        completion: null,
        words: [],
        phones: [],
      },
    ],
    words: [{ word: text, referenceWord: text, accuracy: score, fluency: null, matchTag: '0', issue: 'NONE', phones: [] }],
  };
}

describe('assignmentSpeech', () => {
  it('joins sentence text by seq and falls back to section text', () => {
    expect(buildSectionReferenceText({
      text: 'full text',
      sentences: [
        { seq: 2, lineNo: 2, roleName: null, text: 'second', startMs: null, endMs: null },
        { seq: 1, lineNo: 1, roleName: null, text: 'first', startMs: null, endMs: null },
      ],
    })).toBe('first second');
    expect(buildSectionReferenceText({ text: ' full text ', sentences: [] })).toBe('full text');
  });

  it('adds two seconds to valid audio durations only', () => {
    expect(autoSubmitDelayMs(19000)).toBe(21000);
    expect(autoSubmitDelayMs(0)).toBeNull();
    expect(autoSubmitDelayMs(null)).toBeNull();
    expect(sentenceAutoSubmitDelayMs(1000, 4000)).toBe(5000);
    expect(sentenceAutoSubmitDelayMs(4000, 1000)).toBeNull();
    expect(sentenceAutoSubmitDelayMs(null, 1000)).toBeNull();
  });

  it('aggregates report averages and deduplicates sentences', () => {
    const merged = aggregatePracticeReport([report(80, 1, 'first'), report(90, 2, 'second'), report(70, 1, 'first again')]);
    expect(merged).not.toBeNull();
    expect(merged?.score).toBe(80);
    expect(merged?.accuracy).toBe(80);
    expect(merged?.fluency).toBe(82);
    expect(merged?.completion).toBeNull();
    expect(merged?.sentences.map((sentence) => sentence.text)).toEqual(['first again', 'second']);
    expect(merged?.words).toHaveLength(3);
    expect(aggregatePracticeReport([])).toBeNull();
  });

  it('formats countdown', () => {
    expect(countdownText(3)).toBe('00:03');
    expect(countdownText(65)).toBe('01:05');
    expect(countdownText(-1)).toBe('00:00');
  });
});
