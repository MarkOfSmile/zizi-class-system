import { correctionsText, correctionText, problemText, wordStatusTone } from './wordResult';

describe('word result utils', () => {
  it('maps word status tone', () => {
    expect(wordStatusTone('CORRECT')).toBe('success');
    expect(wordStatusTone('MISREAD')).toBe('danger');
    expect(wordStatusTone('MISSING')).toBe('danger');
  });

  it('formats problem word text', () => {
    expect(problemText({ word: 'apples', type: 'MISREAD' })).toBe('「apples」读错');
    expect(problemText({ word: 'red', type: 'MISSING' })).toBe('漏读「red」');
  });

  it('formats corrections', () => {
    expect(correctionText({ kind: 'FLAG', flag: 'NOT_JOINED' })).toBe('未加入');
    expect(correctionText({ kind: 'FLAG', flag: 'LISTEN_UNFINISHED' })).toBe('听力未完成');
    expect(correctionText({ kind: 'FLAG', flag: 'UNFINISHED' })).toBe('未完成');
    expect(correctionText({ kind: 'WORD', word: 'apples', type: 'MISREAD' })).toBe('apples 读错');
    expect(
      correctionsText([
        { kind: 'FLAG', flag: 'NOT_JOINED' },
        { kind: 'WORD', word: 'red', type: 'MISSING' },
      ]),
    ).toBe('未加入、red 漏读');
  });

  it('returns empty text for empty corrections', () => {
    expect(correctionsText([])).toBe('');
  });
});
