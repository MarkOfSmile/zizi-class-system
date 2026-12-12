/**
 * 课本列表：年级筛选、四态与下拉刷新。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { FlatList, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../api/client';
import { textbooksApi } from '../../api/textbooks';
import type { Textbook } from '../../api/types';
import { ensureTextCache } from '../../offline/resourceCache';
import {
  Card,
  Chip,
  EmptyState,
  ErrorState,
  NavBar,
  Page,
  SkeletonList,
} from '../../components/base';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

const GRADES = [
  { value: 1, label: '一年级' },
  { value: 2, label: '二年级' },
  { value: 3, label: '三年级' },
  { value: 4, label: '四年级' },
  { value: 5, label: '五年级' },
  { value: 6, label: '六年级' },
];

export default function TextbooksScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [grade, setGrade] = useState<number | null>(null);
  const [textbooks, setTextbooks] = useState<Textbook[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const requestIdRef = useRef(0);

  const load = useCallback(async (mode: 'reset' | 'refresh') => {
    const requestId = requestIdRef.current + 1;
    requestIdRef.current = requestId;
    if (mode === 'refresh') {
      setRefreshing(true);
    } else {
      setLoading(true);
      setError('');
    }
    try {
      const cacheId = grade === null ? 'all' : `grade-${grade}`;
      const list = await ensureTextCache(
        'textbook-list',
        cacheId,
        () => textbooksApi.list(grade ?? undefined),
      );
      if (requestId !== requestIdRef.current) {
        return;
      }
      setTextbooks(list);
      setError('');
    } catch (err) {
      if (requestId !== requestIdRef.current) {
        return;
      }
      if (mode === 'refresh') {
        toast(errorMessage(err));
      } else {
        setTextbooks([]);
        setError(errorMessage(err));
      }
    } finally {
      if (requestId === requestIdRef.current) {
        setLoading(false);
        setRefreshing(false);
      }
    }
  }, [grade, toast]);

  useFocusEffect(
    useCallback(() => {
      void load('reset');
    }, [load]),
  );

  const emptyTitle = grade === null ? '课本正在准备中，稍后再来。' : '该年级暂无课本';

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={<NavBar title="课本朗读" onBack={() => router.back()} />}
    >
      <FlatList
        data={loading || error ? [] : textbooks}
        keyExtractor={(item) => item.id}
        contentContainerStyle={styles.listContent}
        refreshing={refreshing}
        onRefresh={() => {
          void load('refresh');
        }}
        ListHeaderComponent={
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.chipRow}
            style={styles.chipScroll}
          >
            <Chip
              label="全部"
              active={grade === null}
              onPress={() => setGrade(null)}
            />
            {GRADES.map((item) => (
              <Chip
                key={item.value}
                label={item.label}
                active={grade === item.value}
                onPress={() => setGrade(item.value)}
              />
            ))}
          </ScrollView>
        }
        ListEmptyComponent={
          loading ? (
            <SkeletonList rows={3} />
          ) : error ? (
            <ErrorState message={error} onRetry={() => load('reset')} />
          ) : (
            <View style={styles.emptyWrap}>
              <EmptyState
                title={emptyTitle}
                description={grade === null ? '管理员正在录入课本内容。' : '换一个年级看看吧。'}
                icon="layers"
              />
            </View>
          )
        }
        renderItem={({ item }) => (
          <Pressable
            testID={`textbook-row-${item.id}`}
            onPress={() => router.push(`/textbooks/${item.id}`)}
          >
            <Card padding={16}>
              <View style={styles.bookRow}>
                <View style={styles.bookMain}>
                  <Text style={styles.bookName} numberOfLines={1}>
                    {item.name}
                  </Text>
                  <Text style={styles.bookMeta}>
                    共 {item.unitCount} 个单元 / {item.lessonCount} 篇课文
                  </Text>
                </View>
                <Text style={styles.chev}>›</Text>
              </View>
            </Card>
          </Pressable>
        )}
      />
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    page: { flex: 1, paddingHorizontal: 0, paddingBottom: 0 },
    listContent: { flexGrow: 1, paddingHorizontal: tokens.spacing.page, paddingBottom: 24, gap: 12 },
    chipScroll: { marginHorizontal: -tokens.spacing.page },
    chipRow: {
      gap: 8,
      paddingHorizontal: tokens.spacing.page,
      paddingBottom: 2,
    },
    bookRow: { flexDirection: 'row', alignItems: 'center', gap: 12 },
    bookMain: { flex: 1, gap: 5 },
    bookName: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg },
    bookMeta: { fontSize: 12, color: tokens.colors.fg3 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
    emptyWrap: { flex: 1, justifyContent: 'center', paddingVertical: 24 },
  });
}
