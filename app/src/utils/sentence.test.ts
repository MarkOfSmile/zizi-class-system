import {
  mergeSentences,
  normalizeSentences,
  splitSentence,
  splitSentences,
  type EditableSentence,
} from './sentence';

describe('splitSentences', () => {
  it('splits on sentence terminators and keeps punctuation', () => {
    expect(splitSentences('Hello world. How are you? I am fine!')).toEqual([
      'Hello world.',
      'How are you?',
      'I am fine!',
    ]);
  });

  it('keeps repeated and combined terminators together', () => {
    expect(splitSentences('Wait... What?! Really?!')).toEqual([
      'Wait...',
      'What?!',
      'Really?!',
    ]);
  });

  it('returns empty array for blank text', () => {
    expect(splitSentences('')).toEqual([]);
    expect(splitSentences('   \n\t ')).toEqual([]);
  });

  it('collapses whitespace and trims each sentence', () => {
    expect(splitSentences('  Hello   world.\n  Next   line.  ')).toEqual([
      'Hello world.',
      'Next line.',
    ]);
  });

  it('does not split title abbreviations', () => {
    expect(splitSentences('Mr. Smith met Mrs. Jones near St. Mary. They talked.')).toEqual([
      'Mr. Smith met Mrs. Jones near St. Mary.',
      'They talked.',
    ]);
  });

  it('does not split latin abbreviations and numbers', () => {
    expect(splitSentences('Use e.g. apples, i.e. fruit. See No. 5 now.')).toEqual([
      'Use e.g. apples, i.e. fruit.',
      'See No. 5 now.',
    ]);
  });

  it('keeps U.S. inside a sentence but allows it to end one', () => {
    expect(splitSentences('I live in the U.S. government district.')).toEqual([
      'I live in the U.S. government district.',
    ]);
    expect(splitSentences('I live in the U.S. It is big.')).toEqual([
      'I live in the U.S.',
      'It is big.',
    ]);
  });

  it('keeps etc. inside a continuing sentence', () => {
    expect(splitSentences('Bring pens, etc. and paper. Then sit down.')).toEqual([
      'Bring pens, etc. and paper.',
      'Then sit down.',
    ]);
  });

  it('does not split decimals', () => {
    expect(splitSentences('Pi is about 3.14 approximately.')).toEqual([
      'Pi is about 3.14 approximately.',
    ]);
  });
});

describe('mergeSentences', () => {
  const sentences: EditableSentence[] = [
    { id: 'a', text: 'First sentence.' },
    { id: 'b', text: 'Second sentence.' },
    { id: 'c', text: 'Third sentence.' },
  ];

  it('merges adjacent sentences and keeps the first id', () => {
    expect(mergeSentences(sentences, 1)).toEqual([
      { id: 'a', text: 'First sentence.' },
      { id: 'b', text: 'Second sentence. Third sentence.' },
    ]);
  });

  it('returns a copy when index is out of range', () => {
    const result = mergeSentences(sentences, 2);
    expect(result).toEqual(sentences);
    expect(result).not.toBe(sentences);
    expect(result[0]).not.toBe(sentences[0]);
  });

  it('does not mutate the input array', () => {
    mergeSentences(sentences, 0);
    expect(sentences).toEqual([
      { id: 'a', text: 'First sentence.' },
      { id: 'b', text: 'Second sentence.' },
      { id: 'c', text: 'Third sentence.' },
    ]);
  });
});

describe('splitSentence', () => {
  it('splits at the word midpoint and keeps punctuation in the first half', () => {
    expect(splitSentence({ id: 's1', text: 'Hello brave new world.' })).toEqual([
      { id: 's1', text: 'Hello brave.' },
      { text: 'new world' },
    ]);
  });

  it('puts the larger half first for odd word counts', () => {
    expect(splitSentence({ text: 'One two three four five' })).toEqual([
      { text: 'One two three' },
      { text: 'four five' },
    ]);
  });

  it('returns a copy when there are fewer than two words', () => {
    const sentence = { id: 's1', text: 'Hello!' };
    const result = splitSentence(sentence);
    expect(result).toEqual([sentence]);
    expect(result[0]).not.toBe(sentence);
  });

  it('does not mutate the input sentence', () => {
    const sentence = { id: 's1', text: 'Hello brave new world.' };
    splitSentence(sentence);
    expect(sentence).toEqual({ id: 's1', text: 'Hello brave new world.' });
  });
});

describe('normalizeSentences', () => {
  it('trims, collapses whitespace, drops empty items and keeps ids', () => {
    expect(normalizeSentences([
      { id: 'a', text: '  Hello   world  ' },
      { text: '   ' },
      { id: 'b', text: '\n Next\tline ' },
    ])).toEqual([
      { id: 'a', text: 'Hello world' },
      { id: 'b', text: 'Next line' },
    ]);
  });

  it('does not mutate the input list', () => {
    const input = [{ id: 'a', text: '  Hello  ' }];
    normalizeSentences(input);
    expect(input).toEqual([{ id: 'a', text: '  Hello  ' }]);
  });
});
