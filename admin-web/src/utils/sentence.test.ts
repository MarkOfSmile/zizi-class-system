import { describe, expect, it } from 'vitest';
import {
  mergeSentences,
  normalizeSentences,
  splitSentence,
  splitSentences,
} from './sentence';

describe('splitSentences', () => {
  it('splits by terminal punctuation and keeps punctuation', () => {
    expect(splitSentences('Hello world. How are you? I am fine!')).toEqual([
      'Hello world.',
      'How are you?',
      'I am fine!',
    ]);
  });

  it('protects common abbreviations', () => {
    expect(splitSentences('Mr. Smith went home. He was tired.')).toEqual([
      'Mr. Smith went home.',
      'He was tired.',
    ]);
    expect(splitSentences('Use e.g. apples and pears. Then wait.')).toEqual([
      'Use e.g. apples and pears.',
      'Then wait.',
    ]);
  });

  it('returns empty for blank input and keeps tail without punctuation', () => {
    expect(splitSentences('   ')).toEqual([]);
    expect(splitSentences('Hello world')).toEqual(['Hello world']);
  });
});

describe('mergeSentences', () => {
  it('merges adjacent sentences and keeps the first id', () => {
    expect(mergeSentences([
      { id: 'a', text: 'First.' },
      { id: 'b', text: 'Second.' },
      { text: 'Third.' },
    ], 0)).toEqual([
      { id: 'a', text: 'First. Second.' },
      { text: 'Third.' },
    ]);
  });

  it('returns a copy when index is out of range', () => {
    const input = [{ id: 'a', text: 'Only.' }];
    const result = mergeSentences(input, 0);
    expect(result).toEqual(input);
    expect(result).not.toBe(input);
  });
});

describe('splitSentence', () => {
  it('splits at the word midpoint and keeps punctuation in the first part', () => {
    expect(splitSentence({ id: 'a', text: 'Hello world.' })).toEqual([
      { id: 'a', text: 'Hello.' },
      { text: 'world' },
    ]);
  });

  it('cannot split a single word', () => {
    expect(splitSentence({ id: 'a', text: 'Hello.' })).toEqual([
      { id: 'a', text: 'Hello.' },
    ]);
  });
});

describe('normalizeSentences', () => {
  it('trims, collapses whitespace and drops empty sentences', () => {
    expect(normalizeSentences([
      { id: 'a', text: '  Hello   world.  ' },
      { text: '   ' },
      { text: 'Second.' },
    ])).toEqual([
      { id: 'a', text: 'Hello world.' },
      { text: 'Second.' },
    ]);
  });
});
