/**
 * 朗读业务组件：错词高亮、得分徽标与可点击的句子行。
 */
import React, { useMemo } from 'react';
import {
  Pressable,
  StyleSheet,
  Text,
  View,
  type StyleProp,
  type TextStyle,
  type ViewStyle,
} from 'react-native';
import type { WordIssue } from '../../api/types';
import { useTheme } from '../../ui/theme';

const WORD_PATTERN = /[A-Za-z]+(?:['’][A-Za-z]+)*/g;

/** 归一化词：忽略大小写，去掉词首尾标点（保留词内撇号）。 */
export function normalizeWord(word: string): string {
  return word.toLowerCase().replace(/^[^a-z0-9'’]+|[^a-z0-9'’]+$/g, '');
}

interface TextSegment {
  value: string;
  word: boolean;
}

function splitByWords(text: string): TextSegment[] {
  const segments: TextSegment[] = [];
  let lastIndex = 0;
  for (const match of text.matchAll(WORD_PATTERN)) {
    const index = match.index ?? 0;
    if (index > lastIndex) {
      segments.push({ value: text.slice(lastIndex, index), word: false });
    }
    segments.push({ value: match[0], word: true });
    lastIndex = index + match[0].length;
  }
  if (lastIndex < text.length) {
    segments.push({ value: text.slice(lastIndex), word: false });
  }
  return segments;
}

export interface WordHighlightProps {
  text: string;
  errorWords?: WordIssue[];
  style?: StyleProp<TextStyle>;
  numberOfLines?: number;
}

/**
 * 按词边界高亮错词；"ruler." 与 "Ruler" 均能命中 "ruler"。
 */
export function WordHighlight({ text, errorWords, style, numberOfLines }: WordHighlightProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const wrongWords = useMemo(() => {
    const set = new Set<string>();
    (errorWords ?? []).forEach((item) => {
      const word = normalizeWord(item.word);
      if (word) {
        set.add(word);
      }
    });
    return set;
  }, [errorWords]);

  const segments = useMemo(() => splitByWords(text), [text]);

  return (
    <Text style={style} numberOfLines={numberOfLines}>
      {segments.map((segment, index) => {
        if (segment.word && wrongWords.has(normalizeWord(segment.value))) {
          return (
            <Text key={`${index}-${segment.value}`} style={styles.highlight}>
              {segment.value}
            </Text>
          );
        }
        return segment.value;
      })}
    </Text>
  );
}

export interface ScoreBadgeProps {
  /** 未练过时传 undefined。 */
  score?: number;
  style?: StyleProp<ViewStyle>;
}

/** 句子行右侧的分数（未练显示「未读」）。 */
export function ScoreBadge({ score, style }: ScoreBadgeProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const empty = score === undefined;
  return (
    <View style={[styles.scoreBadge, empty && styles.scoreBadgeEmpty, style]}>
      <Text style={[styles.scoreBadgeText, empty && styles.scoreBadgeTextEmpty]}>
        {empty ? '未读' : score}
      </Text>
    </View>
  );
}

export interface SentenceRowProps {
  seq: number;
  text: string;
  score?: number;
  errorWords?: WordIssue[];
  /** 当前正在练习的句子。 */
  active?: boolean;
  /** 录音/评分中禁止切换。 */
  disabled?: boolean;
  onPress?: () => void;
}

/** 本课句子列表行：序号、文本与得分。 */
export function SentenceRow({
  seq,
  text,
  score,
  errorWords,
  active,
  disabled,
  onPress,
}: SentenceRowProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <Pressable
      testID={`sentence-row-${seq}`}
      onPress={onPress}
      disabled={!onPress}
      accessibilityRole={onPress ? 'button' : undefined}
      accessibilityState={{ selected: Boolean(active), disabled: Boolean(disabled) }}
      style={[styles.sentenceRow, active && styles.sentenceRowActive]}
    >
      <Text style={[styles.sentenceSeq, active && styles.sentenceSeqActive]}>{seq}</Text>
      <WordHighlight
        text={text}
        errorWords={errorWords}
        style={[styles.sentenceText, active && styles.sentenceTextActive]}
        numberOfLines={2}
      />
      <ScoreBadge score={score} />
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    highlight: {
      color: tokens.colors.danger,
      backgroundColor: tokens.colors.dangerSoft,
      borderRadius: 4,
    },
    scoreBadge: {
      minWidth: 38,
      minHeight: 24,
      paddingHorizontal: 8,
      borderRadius: tokens.radius.pill,
      backgroundColor: tokens.colors.surface2,
      alignItems: 'center',
      justifyContent: 'center',
    },
    scoreBadgeEmpty: { backgroundColor: 'transparent' },
    scoreBadgeText: {
      fontSize: 13,
      fontWeight: '600',
      color: tokens.colors.fg,
      fontVariant: ['tabular-nums'],
    },
    scoreBadgeTextEmpty: { fontSize: 11, fontWeight: '400', color: tokens.colors.fg3 },
    sentenceRow: {
      minHeight: 52,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 12,
      paddingVertical: 10,
      borderRadius: tokens.radius.item,
    },
    sentenceRowActive: { backgroundColor: tokens.colors.surface2 },
    sentenceSeq: {
      width: 22,
      fontSize: 12,
      color: tokens.colors.fg3,
      textAlign: 'center',
      fontVariant: ['tabular-nums'],
    },
    sentenceSeqActive: { color: tokens.colors.accent, fontWeight: '600' },
    sentenceText: { flex: 1, fontSize: 14, lineHeight: 21, color: tokens.colors.fg2 },
    sentenceTextActive: { color: tokens.colors.fg, fontWeight: '500' },
  });
}
