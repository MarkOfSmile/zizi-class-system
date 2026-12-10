/**
 * 英文句子编辑工具：粘贴正文自动切句、合并/拆分、规范化。
 *
 * <p>切句只处理 `.`、`!`、`?` 结尾并保留标点；常见缩写内部的句点用占位符保护，
 * 避免把 `Mr. Smith`、`U.S. government` 等误切。</p>
 */

export interface EditableSentence {
  id?: string;
  text: string;
}

/** 被保护的句点占位符；使用不可见控制字符，避免与正文冲突。 */
const PROTECTED_DOT = '\u0001';

/** 标题类缩写：Mr. Smith、Dr. Jones、St. Mary 等。 */
const TITLE_ABBREVIATION = /\b(Mr|Mrs|Ms|Dr|St)\.(?=\s+[A-Za-z])/gi;
/** 编号缩写：No. 5。 */
const NUMBER_ABBREVIATION = /\bNo\.(?=\s+\d)/g;
/** 拉丁缩写：e.g. apples、i.e. fruit。 */
const LATIN_ABBREVIATION = /\b(e\.g|i\.e)\.(?=\s+\S)/gi;
/** 国家缩写：the U.S. government（后接小写继续同句）。 */
const INITIALISM_ABBREVIATION = /\bU\.S\.(?=\s+[a-z])/g;
/** 列举缩写：pens, etc. and paper。 */
const ETC_ABBREVIATION = /\betc\.(?=\s+[a-z])/gi;

/** 句末标点及其后紧跟的收尾引号/括号。 */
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

/**
 * 按句末标点切分文本；保留标点、折叠空白、空文本返回空数组。
 */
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

/**
 * 合并第 index 与 index+1 句，空格连接并保留前句 id；越界返回输入副本。
 */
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

/**
 * 按词数中点把一句拆成两句；前句保留 id，句末标点留在前半，新句无 id。
 *
 * <p>不足两个词时无法拆分，返回输入副本。</p>
 */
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

/**
 * 规范化句子列表：trim、折叠空白、去空，保留原 id。
 */
export function normalizeSentences(sentences: EditableSentence[]): EditableSentence[] {
  const result: EditableSentence[] = [];
  sentences.forEach((sentence) => {
    const text = collapseWhitespace(sentence.text);
    if (!text) {
      return;
    }
    const next: EditableSentence = { ...sentence, text };
    result.push(next);
  });
  return result;
}
