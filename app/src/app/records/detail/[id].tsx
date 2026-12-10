/**
 * 练习详情：练习当时的句子快照与得分。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { recordsApi } from '../../../api/records';
import type { ReadingRecordDetail } from '../../../api/types';
import {
  Card,
  ErrorState,
  NavBar,
  Page,
  StatusTag,
} from '../../../components/base';
import { WordHighlight } from '../../../components/reading/WordHighlight';
import { useTheme } from '../../../ui/theme';
import { formatDateTime } from '../../../utils/format';

export default function ReadingRecordDetailScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const recordId = typeof params.id === 'string' ? params.id : '';
  const [record, setRecord] = useState<ReadingRecordDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    if (!recordId) {
      setError('记录 id 缺失');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const result = await recordsApi.detail(recordId);
      setRecord(result);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [recordId]);

  useEffect(() => {
    void load();
  }, [load]);

  const subtitle = record
    ? `${formatDateTime(record.practicedAt)} · ${record.textbookName} ${record.unitName}`
    : undefined;

  return (
    <Page
      header={
        <NavBar title="练习详情" subtitle={subtitle} onBack={() => router.back()} />
      }
    >
      {loading ? (
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      ) : error || !record ? (
        <ErrorState message={error || '记录加载失败'} onRetry={load} />
      ) : (
        <>
          <Card padding={16}>
            <View style={styles.summaryRow}>
              <View style={styles.scoreBlock}>
                <Text style={styles.label}>本次总分</Text>
                <View style={styles.scoreLine}>
                  <Text style={styles.scoreValue}>{record.totalScore}</Text>
                  <Text style={styles.scoreUnit}>分</Text>
                </View>
              </View>
              <StatusTag tone={record.completed ? 'success' : 'pending'}>
                {record.completed ? '已完成' : '未完成'} {record.practicedCount}/
                {record.totalCount} 句
              </StatusTag>
            </View>
          </Card>

          <Card padding={4}>
            {record.sentences.map((sentence, index) => (
              <View
                key={`${sentence.seq}-${index}`}
                style={[styles.sentenceRow, index > 0 && styles.divider]}
              >
                <Text style={styles.seq}>{sentence.seq}</Text>
                <WordHighlight
                  text={sentence.text}
                  errorWords={sentence.errorWords}
                  style={styles.sentenceText}
                />
                <Text style={styles.sentenceScore}>{sentence.score}</Text>
              </View>
            ))}
          </Card>

          <Text style={styles.footnote}>
            这是练习当时的句子和分数，之后课文改动不会影响这里。
          </Text>
        </>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { alignItems: 'center', paddingVertical: 80 },
    summaryRow: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 12,
    },
    scoreBlock: { gap: 4 },
    label: { fontSize: 12, color: tokens.colors.fg3 },
    scoreLine: { flexDirection: 'row', alignItems: 'baseline', gap: 3 },
    scoreValue: {
      fontSize: 38,
      lineHeight: 44,
      fontWeight: '700',
      color: tokens.colors.fg,
      fontVariant: ['tabular-nums'],
    },
    scoreUnit: { fontSize: 12, color: tokens.colors.fg3 },
    sentenceRow: {
      minHeight: 54,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 12,
      paddingVertical: 10,
    },
    divider: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    seq: {
      width: 22,
      fontSize: 12,
      color: tokens.colors.fg3,
      textAlign: 'center',
      fontVariant: ['tabular-nums'],
    },
    sentenceText: { flex: 1, fontSize: 14, lineHeight: 21, color: tokens.colors.fg2 },
    sentenceScore: {
      fontSize: 15,
      fontWeight: '600',
      color: tokens.colors.fg,
      fontVariant: ['tabular-nums'],
    },
    footnote: {
      paddingHorizontal: 4,
      fontSize: 11,
      lineHeight: 18,
      color: tokens.colors.fg3,
      textAlign: 'center',
    },
  });
}
