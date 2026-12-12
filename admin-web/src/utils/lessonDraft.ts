import { useCallback, useState } from 'react';
import type { AdminLesson, SaveLessonRequest } from '../api/types';
import {
  mergeSentences,
  normalizeSentences,
  splitSentence,
  splitSentences,
  type EditableSentence,
} from './sentence';

export interface LessonDraft {
  unitName: string;
  title: string;
  content: string;
  sentences: EditableSentence[];
  dirty: boolean;
  autoSplit: boolean;
}

export function createEmptyLessonDraft(): LessonDraft {
  return { unitName: '', title: '', content: '', sentences: [], dirty: false, autoSplit: false };
}

export function createLessonDraftFromDetail(detail: AdminLesson): LessonDraft {
  return {
    unitName: detail.unitName,
    title: detail.title,
    content: detail.sentences.map((sentence) => sentence.text).join(' '),
    sentences: detail.sentences.map((sentence) => ({ id: sentence.id, text: sentence.text })),
    dirty: false,
    autoSplit: false,
  };
}

function autoSentences(content: string): EditableSentence[] {
  return splitSentences(content).map((text) => ({ text }));
}

export function normalizedLessonSentences(draft: LessonDraft): EditableSentence[] {
  return normalizeSentences(draft.sentences);
}

export function validateLessonDraft(draft: LessonDraft): string | null {
  if (!draft.unitName.trim() || !draft.title.trim()) {
    return '请填写单元和标题';
  }
  if (!draft.content.trim()) {
    return '请输入课文内容';
  }
  const sentences = normalizedLessonSentences(draft);
  if (sentences.length === 0) {
    return '课文至少保留一句';
  }
  if (sentences.length > 300) {
    return '课文最多保留 300 句';
  }
  if (sentences.some((sentence) => sentence.text.length > 500)) {
    return '每句不能超过 500 字';
  }
  return null;
}

export function toSaveLessonRequest(draft: LessonDraft): SaveLessonRequest {
  const sentences = normalizedLessonSentences(draft);
  return {
    unitName: draft.unitName.trim(),
    title: draft.title.trim(),
    content: draft.content.trim(),
    sentences: sentences.map((sentence) => ({
      ...(sentence.id ? { id: sentence.id } : {}),
      text: sentence.text,
    })),
  };
}

export function useLessonDraft(initial: LessonDraft = createEmptyLessonDraft()) {
  const [draft, setDraft] = useState<LessonDraft>(initial);

  const reset = useCallback((next: LessonDraft) => {
    setDraft(next);
  }, []);

  const setUnitName = useCallback((unitName: string) => {
    setDraft((current) => ({ ...current, unitName }));
  }, []);

  const setTitle = useCallback((title: string) => {
    setDraft((current) => ({ ...current, title }));
  }, []);

  const setContent = useCallback((content: string) => {
    setDraft((current) => {
      const firstContent = current.content.trim().length === 0;
      const shouldAutoSplit = !current.dirty
        && content.trim().length > 0
        && (current.autoSplit || firstContent || current.sentences.length === 0);
      return {
        ...current,
        content,
        sentences: shouldAutoSplit ? autoSentences(content) : current.sentences,
        autoSplit: shouldAutoSplit ? true : current.autoSplit,
      };
    });
  }, []);

  const mergeAt = useCallback((index: number) => {
    setDraft((current) => ({
      ...current,
      dirty: true,
      autoSplit: false,
      sentences: mergeSentences(current.sentences, index),
    }));
  }, []);

  const splitAt = useCallback((index: number) => {
    setDraft((current) => {
      if (index < 0 || index >= current.sentences.length) {
        return current;
      }
      const next = splitSentence(current.sentences[index]);
      const sentences = [
        ...current.sentences.slice(0, index),
        ...next,
        ...current.sentences.slice(index + 1),
      ];
      return { ...current, dirty: true, autoSplit: false, sentences };
    });
  }, []);

  const setSentenceText = useCallback((index: number, text: string) => {
    setDraft((current) => {
      if (index < 0 || index >= current.sentences.length) {
        return current;
      }
      const sentences = current.sentences.map((sentence, sentenceIndex) => (
        sentenceIndex === index ? { ...sentence, text } : sentence
      ));
      return { ...current, dirty: true, autoSplit: false, sentences };
    });
  }, []);

  const regenerate = useCallback(() => {
    setDraft((current) => ({
      ...current,
      dirty: false,
      autoSplit: true,
      sentences: autoSentences(current.content),
    }));
  }, []);

  return {
    draft,
    reset,
    setUnitName,
    setTitle,
    setContent,
    mergeAt,
    splitAt,
    setSentenceText,
    regenerate,
  };
}
