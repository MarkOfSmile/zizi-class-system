/**
 * 历史练习：某篇课文的历史记录分页列表。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { recordsApi } from '../../../api/records';
import type { ReadingRecordSummary } from '../../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  NavBar,
  Page,
  SecondaryButton,
  StatusTag,
} from '../../../components/base';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import { formatDateTime } from '../../../utils/format';

const PAGE_SIZE = 20;

export default function LessonRecordsScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{
    lessonId?: string;
    title?: string;
    subtitle?: string;
  }>();
  const lessonId = typeof params.lessonId === 'string' ? params.lessonId : '';
  const title = typeof params.title === 'string' && params.title ? params.title : '历史练习';
  const subtitle = typeof params.subtitle === 'string' ? params.subtitle : undefined;

  const [records, setRecords] = useState<ReadingRecordSummary[]>([]);
  const [pageNumber, setPageNumber] = useState(1);
  const [totalPage, setTotalPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async (page: number, mode: 'reset' | 'append') => {
    if (!lessonId) {
      setError('课文 id 缺失');
      setLoading(false);
      return;
    }
    if (mode === 'append') {
      setLoadingMore(true);
    } else {
      setLoading(true);
      setError('');
    }
    try {
      const result = await recordsApi.list(lessonId, page, PAGE_SIZE);
      setRecords((current) => (mode === 'reset' ? result.records : [...current, ...result.records]));
      setPageNumber(result.pageParam.pageNumber);
      setTotalPage(result.pageParam.totalPage);
    } catch (err) {
      if (mode === 'append') {
        toast(errorMessage(err));
      } else {
        setError(errorMessage(err));
      }
    } finally {
      setLoading(false);
      setLoadingMore(false);
    }
  }, [lessonId, toast]);

  useEffect(() => {
    void load(1, 'reset');
  }, [load]);

  const hasMore = pageNumber < totalPage;

  return (
    <Page
      header={<NavBar title={title} subtitle={subtitle} onBack={() => router.back()} />}
    >
      {loading ? (
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      ) : error ? (
        <ErrorState message={error} onRetry={() => load(1, 'reset')} />
      ) : records.length === 0 ? (
        <EmptyState
          title="还没有练习记录"
          description="完成一次跟读并点『结束练习』后，这里会出现记录。"
          icon="wave"
        />
      ) : (
        <>
          <Card>
            {records.map((item, index) => (
              <Pressable
                key={item.id}
                testID={`record-row-${item.id}`}
                onPress={() => router.push(`/records/detail/${item.id}`)}
                style={({ pressed }) => [
                  styles.row,
                  index > 0 && styles.divider,
                  pressed && styles.rowPressed,
                ]}
              >
                <View style={styles.rowMain}>
                  <Text style={styles.time}>{formatDateTime(item.practicedAt)}</Text>
                  <Text style={styles.meta}>
                    已练 {item.practicedCount}/{item.totalCount} 句
                  </Text>
                </View>
                <View style={styles.right}>
                  <Text style={styles.score}>{item.totalScore}</Text>
                  <StatusTag tone={item.completed ? 'success' : 'pending'}>
                    {item.completed ? '已完成' : '未完成'}
                  </StatusTag>
                </View>
                <Text style={styles.chev}>›</Text>
              </Pressable>
            ))}
          </Card>
          {hasMore ? (
            <SecondaryButton
              title={loadingMore ? '加载中…' : '加载更多'}
              onPress={() => {
                if (!loadingMore) {
                  void load(pageNumber + 1, 'append');
                }
              }}
              loading={loadingMore}
              block
            />
          ) : null}
        </>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { alignItems: 'center', paddingVertical: 80 },
    row: {
      minHeight: 70,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 16,
      paddingVertical: 12,
    },
    rowPressed: { backgroundColor: tokens.colors.surface2 },
    divider: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    rowMain: { flex: 1, gap: 5 },
    time: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    meta: { fontSize: 12, color: tokens.colors.fg3 },
    right: { alignItems: 'flex-end', gap: 4 },
    score: {
      fontSize: 20,
      lineHeight: 24,
      fontWeight: '700',
      color: tokens.colors.fg,
      fontVariant: ['tabular-nums'],
    },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
  });
}
