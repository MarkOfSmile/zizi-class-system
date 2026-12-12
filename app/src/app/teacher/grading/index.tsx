/**
 * 老师待批改作业：跨班级汇总学生已提交的书写，直接进入批改。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { ActivityIndicator, FlatList, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { teacherApi } from '../../../api/teacher';
import type { PendingWriting } from '../../../api/types';
import { Card, EmptyState, ErrorState, NavBar, Page, StatusTag } from '../../../components/base';
import { useTheme } from '../../../ui/theme';
import { formatDateTime } from '../../../utils/format';

const PAGE_SIZE = 20;

export default function TeacherGradingScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [items, setItems] = useState<PendingWriting[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [loadingMore, setLoadingMore] = useState(false);
  const [hasMore, setHasMore] = useState(false);
  const [error, setError] = useState('');
  const pageRef = useRef(1);

  const load = useCallback(async (mode: 'initial' | 'refresh') => {
    if (mode === 'refresh') {
      setRefreshing(true);
    } else {
      setLoading(true);
    }
    setError('');
    try {
      const page = await teacherApi.grading.pending(1, PAGE_SIZE);
      setItems(page.records);
      pageRef.current = 1;
      setHasMore(PAGE_SIZE < page.pageParam.total);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  const loadMore = useCallback(async () => {
    if (loadingMore || !hasMore) {
      return;
    }
    setLoadingMore(true);
    try {
      const next = pageRef.current + 1;
      const page = await teacherApi.grading.pending(next, PAGE_SIZE);
      setItems((current) => [...current, ...page.records]);
      pageRef.current = next;
      setHasMore(next * PAGE_SIZE < page.pageParam.total);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoadingMore(false);
    }
  }, [hasMore, loadingMore]);

  useFocusEffect(
    useCallback(() => {
      void load('initial');
    }, [load]),
  );

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={<NavBar title="待批改作业" onBack={() => router.back()} />}
    >
      <FlatList
        data={loading || error ? [] : items}
        keyExtractor={(item) => `${item.homeworkId}:${item.memberId}`}
        contentContainerStyle={styles.list}
        refreshing={refreshing}
        onRefresh={() => void load('refresh')}
        onEndReached={() => void loadMore()}
        onEndReachedThreshold={0.4}
        renderItem={({ item }) => (
          <Pressable
            onPress={() => router.push(`/teacher/grading/${item.homeworkId}/${item.memberId}`)}
          >
            <Card padding={14} style={styles.row}>
              <View style={styles.rowMain}>
                <View style={styles.nameRow}>
                  <Text style={styles.student} numberOfLines={1}>
                    {item.studentName}
                  </Text>
                  <StatusTag tone="pending">待批改</StatusTag>
                </View>
                <Text style={styles.meta} numberOfLines={1}>
                  {item.className} · {item.homeworkTitle}
                </Text>
                <Text style={styles.time}>
                  {item.submittedAt ? `提交于 ${formatDateTime(item.submittedAt)}` : '已提交'}
                </Text>
              </View>
              <Text style={styles.chev}>›</Text>
            </Card>
          </Pressable>
        )}
        ListFooterComponent={
          loadingMore ? (
            <View style={styles.footer}>
              <ActivityIndicator color={tokens.colors.accent} />
            </View>
          ) : undefined
        }
        ListEmptyComponent={
          loading ? (
            <View style={styles.center}>
              <ActivityIndicator color={tokens.colors.accent} />
            </View>
          ) : error ? (
            <ErrorState message={error} onRetry={() => void load('initial')} />
          ) : (
            <View style={styles.empty}>
              <EmptyState
                title="暂无待批改作业"
                description="学生提交书写后会出现在这里，点开即可查看照片并批改。"
                icon="image"
              />
            </View>
          )
        }
      />
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    page: { flex: 1, paddingHorizontal: 0, paddingBottom: 0 },
    list: { flexGrow: 1, paddingHorizontal: tokens.spacing.page, paddingBottom: 24, gap: 10 },
    row: { flexDirection: 'row', alignItems: 'center', gap: 10 },
    rowMain: { flex: 1, gap: 4 },
    nameRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    student: { maxWidth: '70%', fontSize: 15, fontWeight: '600', color: tokens.colors.fg },
    meta: { fontSize: 12, color: tokens.colors.fg2 },
    time: { fontSize: 10.5, color: tokens.colors.fg3 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
    footer: { paddingVertical: 16, alignItems: 'center' },
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', paddingVertical: 48 },
    empty: { flex: 1, justifyContent: 'center', paddingVertical: 24 },
  });
}
