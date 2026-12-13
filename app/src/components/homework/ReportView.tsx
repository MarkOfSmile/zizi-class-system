/**
 * 分数报告：总分/三维度、逐句可折叠的逐词与音素明细。
 *
 * <p>读/背拦截只看总分；老师改分只改总分，这里的明细始终来自腾讯原始结果。</p>
 */
import React, { useMemo, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type {
  SpeechPhoneReport,
  SpeechReport,
  SpeechSentenceReport,
  SpeechWordReport,
} from '../../api/types';
import { useTheme } from '../../ui/theme';
import { Card } from '../base/Card';
import { StatusTag } from '../base/Tags';

export interface ReportViewProps {
  report: SpeechReport | null;
  modeLabel?: string;
  systemScore?: number | null;
  teacherScore?: number | null;
}

const ISSUE_TEXT: Record<string, string> = {
  NONE: '匹配',
  EXTRA: '多读',
  MISSING: '漏读',
  MISREAD: '读错',
  UNKNOWN: '未知',
};

function issueTone(issue: string): 'success' | 'danger' | 'neutral' {
  if (issue === 'NONE') {
    return 'success';
  }
  if (issue === 'EXTRA' || issue === 'MISSING' || issue === 'MISREAD') {
    return 'danger';
  }
  return 'neutral';
}

function scoreText(value: number | null | undefined): string {
  return typeof value === 'number' && Number.isFinite(value) ? String(Math.round(value)) : '—';
}

function PhoneRows({ phones }: { phones: SpeechPhoneReport[] }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  if (phones.length === 0) {
    return null;
  }
  return (
    <View style={styles.phoneWrap}>
      {phones.map((phone, index) => (
        <Text key={`${phone.phone}-${index}`} style={styles.phone}>
          音素 {phone.phone ?? phone.referencePhone ?? '—'} · {scoreText(phone.accuracy)}
          {phone.stress != null ? ` · 重音 ${phone.stress}` : ''}
        </Text>
      ))}
    </View>
  );
}

function WordRows({ words }: { words: SpeechWordReport[] }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  if (words.length === 0) {
    return <Text style={styles.emptyDetail}>暂无逐词明细</Text>;
  }
  return (
    <View style={styles.wordWrap}>
      {words.map((word, index) => (
        <View key={`${word.word}-${index}`} style={styles.wordItem}>
          <View style={styles.wordHead}>
            <Text style={styles.wordText}>{word.word ?? word.referenceWord ?? '—'}</Text>
            <Text style={styles.wordScore}>{scoreText(word.accuracy)}</Text>
            <StatusTag tone={issueTone(word.issue)}>{ISSUE_TEXT[word.issue] ?? '未知'}</StatusTag>
          </View>
          <PhoneRows phones={word.phones} />
        </View>
      ))}
    </View>
  );
}

function SentenceRows({ sentences }: { sentences: SpeechSentenceReport[] }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [expanded, setExpanded] = useState<Set<number>>(() => new Set());
  const toggle = (seq: number) => {
    setExpanded((current) => {
      const next = new Set(current);
      if (next.has(seq)) {
        next.delete(seq);
      } else {
        next.add(seq);
      }
      return next;
    });
  };
  return (
    <View style={styles.sentenceWrap}>
      {sentences.map((sentence) => {
        const open = expanded.has(sentence.seq);
        return (
          <View key={`${sentence.seq}-${sentence.text}`} style={styles.sentenceItem}>
            <Pressable onPress={() => toggle(sentence.seq)} style={styles.sentenceHead}>
              <View style={styles.sentenceMain}>
                <Text style={styles.sentenceTitle} numberOfLines={2}>
                  句 {sentence.seq} · {sentence.text || '（无文本）'}
                </Text>
                <Text style={styles.sentenceScore}>准确 {scoreText(sentence.accuracy)} · 流利 {scoreText(sentence.fluency)}</Text>
              </View>
              <Text style={styles.sentenceValue}>{scoreText(sentence.score)}</Text>
              <Text style={styles.chev}>{open ? '⌄' : '›'}</Text>
            </Pressable>
            {open ? (
              <View style={styles.sentenceBody}>
                <WordRows words={sentence.words ?? []} />
                <PhoneRows phones={sentence.phones ?? []} />
              </View>
            ) : null}
          </View>
        );
      })}
    </View>
  );
}

export function ReportView({ report, modeLabel, systemScore, teacherScore }: ReportViewProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);

  if (!report) {
    return (
      <Card padding={16}>
        <Text style={styles.empty}>暂无报告明细</Text>
      </Card>
    );
  }

  const finalScore = teacherScore ?? systemScore ?? report.score;
  const showTeacher = teacherScore != null && systemScore != null && teacherScore !== systemScore;

  return (
    <View style={styles.wrap}>
      <Card padding={18} style={styles.scoreCard}>
        <View style={styles.scoreHead}>
          <View>
            <Text style={styles.scoreLabel}>总分 · 本次录音</Text>
            <Text style={styles.scoreValue}>{scoreText(finalScore)}</Text>
          </View>
          {modeLabel ? <StatusTag tone="accent">{modeLabel}</StatusTag> : null}
        </View>
        <View style={styles.dims}>
          {[
            { label: '准确度', value: report.accuracy },
            { label: '流利度', value: report.fluency },
            { label: '完整度', value: report.completion },
          ].map((item) => (
            <View key={item.label} style={styles.dim}>
              <Text style={styles.dimValue}>{scoreText(item.value)}</Text>
              <Text style={styles.dimLabel}>{item.label}</Text>
            </View>
          ))}
        </View>
        {showTeacher ? (
          <Text style={styles.teacherHint}>老师分 {scoreText(teacherScore)}（系统分 {scoreText(systemScore)}）</Text>
        ) : null}
        <Text style={styles.hint}>有效/达标只看总分；报告明细不参与判断。</Text>
      </Card>

      <Card padding={14} style={styles.detailCard}>
        {report.sentences.length > 0 ? (
          <>
            <Text style={styles.sectionTitle}>逐句</Text>
            <SentenceRows sentences={report.sentences} />
          </>
        ) : (
          <>
            <Text style={styles.sectionTitle}>逐词</Text>
            <WordRows words={report.words ?? []} />
          </>
        )}
      </Card>
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    wrap: { gap: tokens.spacing.gap12 },
    scoreCard: { gap: 12 },
    scoreHead: { flexDirection: 'row', alignItems: 'flex-start', justifyContent: 'space-between' },
    scoreLabel: { fontSize: 12, color: tokens.colors.fg3 },
    scoreValue: { marginTop: 2, fontSize: 44, fontWeight: '700', color: tokens.colors.fg },
    dims: { flexDirection: 'row', gap: 8 },
    dim: {
      flex: 1,
      alignItems: 'center',
      paddingVertical: 10,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    dimValue: { fontSize: 18, fontWeight: '700', color: tokens.colors.fg },
    dimLabel: { marginTop: 2, fontSize: 11, color: tokens.colors.fg3 },
    teacherHint: { fontSize: 12, color: tokens.colors.accent },
    hint: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    detailCard: { gap: 10 },
    sectionTitle: { fontSize: 13, fontWeight: '700', color: tokens.colors.fg },
    empty: { fontSize: 13, color: tokens.colors.fg3, textAlign: 'center', paddingVertical: 12 },
    emptyDetail: { fontSize: 12, color: tokens.colors.fg3 },
    sentenceWrap: { gap: 6 },
    sentenceItem: {
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
      overflow: 'hidden',
    },
    sentenceHead: { flexDirection: 'row', alignItems: 'center', padding: 10, gap: 8 },
    sentenceMain: { flex: 1, gap: 2 },
    sentenceTitle: { fontSize: 12.5, fontWeight: '600', color: tokens.colors.fg },
    sentenceScore: { fontSize: 11, color: tokens.colors.fg3 },
    sentenceValue: { fontSize: 17, fontWeight: '700', color: tokens.colors.accent },
    chev: { fontSize: 16, color: tokens.colors.fg3, width: 14, textAlign: 'right' },
    sentenceBody: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
      padding: 10,
      gap: 8,
      backgroundColor: tokens.colors.surface,
    },
    wordWrap: { gap: 8 },
    wordItem: { gap: 4 },
    wordHead: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    wordText: { flex: 1, fontSize: 12.5, fontWeight: '600', color: tokens.colors.fg },
    wordScore: { fontSize: 12, color: tokens.colors.fg2 },
    phoneWrap: { paddingLeft: 2, gap: 2 },
    phone: { fontSize: 11, color: tokens.colors.fg3 },
  });
}
