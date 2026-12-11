/**
 * 班级作业列表：按发布时间倒序分页。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, FlatList, StyleSheet, View } from 'react-native';
import { classesApi } from '../../api/classes';
import { errorMessage } from '../../api/client';
import { studentHomeworksApi } from '../../api/studentHomeworks';
import type { HomeworkSummary } from '../../api/types';
import { EmptyState, ErrorState, NavBar, Page } from '../../components/base';
import { HomeworkCard } from '../../components/homework/HomeworkCard';
import { useTheme } from '../../ui/theme';

const PAGE_SIZE = 20;

export default function ClassHomeworksScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const classId = typeof params.id === 'string' ? params.id : '';
  const [className, setClassName] = useState('');
  const [homeworks, setHomeworks] = useState<HomeworkSummary[]>([]);
  const [pageNumber, setPageNumber] = useState(1);
  const [totalPage, setTotalPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async (page: number, mode: 'reset' | 'append') => {
    if (mode === 'reset') {
      setError('');
      setLoading(true);
    } else {
      setLoadingMore(true);
    }
    try {
      const result = await studentHomeworksApi.listByClass(classId, page, PAGE_SIZE);
      setHomeworks((current) => (mode === 'reset' ? result.records : [...current, ...result.records]));
      setPageNumber(result.pageParam.pageNumber);
      setTotalPage(result.pageParam.totalPage);
    } catch (err) {
      if (mode === 'reset') {
        setError(errorMessage(err));
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
      setLoadingMore(false);
    }
  }, [classId]);

  useFocusEffect(
    useCallback(() => {
      void load(1, 'reset');
      classesApi.list()
        .then((items) => {
          const found = items.find((item) => item.id === classId);
          setClassName(found?.name ?? '班级作业');
        })
        .catch(() => undefined);
    }, [classId, load]),
  );

  const loadMore = () => {
    if (loading || loadingMore || pageNumber >= totalPage) {
      return;
    }
    void load(pageNumber + 1, 'append');
  };

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={<NavBar title={className || '班级作业'} onBack={() => router.back()} />}
    >
      <FlatList
        data={loading || error ? [] : homeworks}
        keyExtractor={(item) => item.id}
        contentContainerStyle={styles.list}
        refreshing={refreshing}
        onRefresh={() => {
          setRefreshing(true);
          void load(1, 'reset');
        }}
        onEndReached={loadMore}
        onEndReachedThreshold={0.3}
        renderItem={({ item }) => (
          <HomeworkCard homework={item} onPress={() => router.push(`/homeworks/${item.id}`)} />
        )}
        ListEmptyComponent={
          loading ? (
            <View style={styles.center}>
              <ActivityIndicator color={tokens.colors.accent} />
            </View>
          ) : error ? (
            <ErrorState message={error} onRetry={() => void load(1, 'reset')} />
          ) : (
            <View style={styles.empty}>
              <EmptyState
                title="还没有作业"
                description="老师发布作业后会出现在这里。"
                icon="script"
              />
            </View>
          )
        }
        ListFooterComponent={
          loadingMore ? <ActivityIndicator color={tokens.colors.accent} style={styles.footer} /> : undefined
        }
      />
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    page: { flex: 1, paddingHorizontal: 0, paddingBottom: 0 },
    list: { flexGrow: 1, paddingHorizontal: tokens.spacing.page, paddingBottom: 24, gap: 10 },
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', paddingVertical: 48 },
    empty: { flex: 1, justifyContent: 'center', paddingVertical: 24 },
    footer: { paddingVertical: 16 },
  });
}
