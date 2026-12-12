/**
 * 英文句子编辑工具：粘贴正文自动切句、合并/拆分、规范化。
 *
 * <p>与 APP 端使用同一套切句规则：只处理 `.`、`!`、`?` 结尾并保留标点；
 * 常见缩写内部的句点用占位符保护，避免把 `Mr. Smith`、`U.S. government` 等误切。</p>
 */

export interface EditableSentence {
  id?: string;
  text: string;
}

const PROTECTED_DOT = '\u0001';

const TITLE_ABBREVIATION = /\b(Mr|Mrs|Ms|Dr|St)\.(?=\s+[A-Za-z])/gi;
const NUMBER_ABBREVIATION = /\bNo\.(?=\s+\d)/g;
const LATIN_ABBREVIATION = /\b(e\.g|i\.e)\.(?=\s+\S)/gi;
const INITIALISM_ABBREVIATION = /\bU\.S\.(?=\s+[a-z])/g;
const ETC_ABBREVIATION = /\betc\.(?=\s+[a-z])/gi;

const TRAILING_PUNCTUATION = /([.!?]+["'”’)\]]*)$/;

function protectDot(match: string): string {
  return `${match.slice(0, -1)}${PROTECTED_DOT}`;
}

function protectAbbreviations(text: string): string {
  return text
    .replace(TITLE_ABBREVIATION, protectDot)
    .replace(NUMBER_ABBREVIATION, protectDot)
    .replace(LATIN_ABBREVIATION, protectDot)
    .replace(INITIALISM_ABBREVIATION, protectDot)
    .replace(ETC_ABBREVIATION, protectDot);
}

function restoreDots(text: string): string {
  return text.replaceAll(PROTECTED_DOT, '.');
}

function collapseWhitespace(text: string): string {
  return text.replace(/\s+/g, ' ').trim();
}

export function splitSentences(text: string): string[] {
  const normalized = collapseWhitespace(text);
  if (!normalized) {
    return [];
  }
  const protectedText = protectAbbreviations(normalized);
  const terminator = /[.!?]+["'”’)\]]*(?=\s+|$)/g;
  const sentences: string[] = [];
  let start = 0;
  let match: RegExpExecArray | null = terminator.exec(protectedText);
  while (match !== null) {
    const end = match.index + match[0].length;
    const sentence = restoreDots(protectedText.slice(start, end)).trim();
    if (sentence) {
      sentences.push(sentence);
    }
    start = end;
    match = terminator.exec(protectedText);
  }
  const tail = restoreDots(protectedText.slice(start)).trim();
  if (tail) {
    sentences.push(tail);
  }
  return sentences;
}

function cloneSentences(sentences: EditableSentence[]): EditableSentence[] {
  return sentences.map((sentence) => ({ ...sentence }));
}

export function mergeSentences(sentences: EditableSentence[], index: number): EditableSentence[] {
  const result = cloneSentences(sentences);
  if (index < 0 || index >= result.length - 1) {
    return result;
  }
  const first = result[index];
  const second = result[index + 1];
  const merged: EditableSentence = {
    text: collapseWhitespace(`${first.text} ${second.text}`),
  };
  if (first.id !== undefined) {
    merged.id = first.id;
  }
  result.splice(index, 2, merged);
  return result;
}

export function splitSentence(sentence: EditableSentence): EditableSentence[] {
  const text = sentence.text.trim();
  const punctuationMatch = text.match(TRAILING_PUNCTUATION);
  const punctuation = punctuationMatch?.[1] ?? '';
  const body = (punctuationMatch ? text.slice(0, punctuationMatch.index) : text).trim();
  const words = body.split(/\s+/).filter(Boolean);
  if (words.length < 2) {
    return [{ ...sentence, text }];
  }
  const midpoint = Math.ceil(words.length / 2);
  const first: EditableSentence = {
    text: `${words.slice(0, midpoint).join(' ')}${punctuation}`,
  };
  if (sentence.id !== undefined) {
    first.id = sentence.id;
  }
  const second: EditableSentence = {
    text: words.slice(midpoint).join(' '),
  };
  return [first, second];
}

export function normalizeSentences(sentences: EditableSentence[]): EditableSentence[] {
  const result: EditableSentence[] = [];
  sentences.forEach((sentence) => {
    const text = collapseWhitespace(sentence.text);
    if (!text) {
      return;
    }
    result.push({ ...sentence, text });
  });
  return result;
}
