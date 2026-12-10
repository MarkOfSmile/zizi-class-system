/**
 * 我的朗读记录：按课文聚合的练习概览。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../api/client';
import { recordsApi } from '../../api/records';
import type { ReadingRecordAggregate } from '../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  NavBar,
  Page,
} from '../../components/base';
import { useTheme } from '../../ui/theme';
import { formatDateTime } from '../../utils/format';

export default function ReadingRecordsScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [records, setRecords] = useState<ReadingRecordAggregate[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await recordsApi.summary();
      setRecords(result);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  return (
    <Page header={<NavBar title="我的朗读记录" onBack={() => router.back()} />}>
      {loading ? (
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : records.length === 0 ? (
        <EmptyState
          title="还没有朗读记录，去课本里练一练吧"
          description="完成一次跟读练习后，这里会显示每篇课文的成绩。"
          icon="wave"
        />
      ) : (
        <View testID="records-summary-list" collapsable={false}>
          <Card>
            {records.map((item, index) => (
              <Pressable
                key={item.lessonId}
                onPress={() =>
                  router.push({
                    pathname: '/records/lesson/[lessonId]',
                    params: {
                      lessonId: item.lessonId,
                      title: item.lessonTitle,
                      subtitle: `${item.textbookName} · ${item.unitName}`,
                    },
                  })
                }
                style={({ pressed }) => [
                  styles.row,
                  index > 0 && styles.divider,
                  pressed && styles.rowPressed,
                ]}
              >
                <View style={styles.rowMain}>
                  <Text style={styles.rowTitle} numberOfLines={2}>
                    {item.textbookName} · {item.unitName} · {item.lessonTitle}
                  </Text>
                  <Text style={styles.rowMeta}>
                    练过 {item.practiceCount} 次 · 最近 {formatDateTime(item.lastPracticedAt)}
                  </Text>
                </View>
                <View style={styles.scoreBlock}>
                  <Text style={styles.scoreValue}>{item.lastScore}</Text>
                  <Text style={styles.scoreLabel}>最近总分</Text>
                </View>
                <Text style={styles.chev}>›</Text>
              </Pressable>
            ))}
          </Card>
        </View>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { alignItems: 'center', paddingVertical: 80 },
    row: {
      minHeight: 76,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 16,
      paddingVertical: 14,
    },
    rowPressed: { backgroundColor: tokens.colors.surface2 },
    divider: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    rowMain: { flex: 1, gap: 5 },
    rowTitle: { fontSize: 14, lineHeight: 20, fontWeight: '600', color: tokens.colors.fg },
    rowMeta: { fontSize: 11, color: tokens.colors.fg3 },
    scoreBlock: { alignItems: 'flex-end', gap: 2 },
    scoreValue: {
      fontSize: 22,
      lineHeight: 26,
      fontWeight: '700',
      color: tokens.colors.fg,
      fontVariant: ['tabular-nums'],
    },
    scoreLabel: { fontSize: 10, color: tokens.colors.fg3 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
  });
}
