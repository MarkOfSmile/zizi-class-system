/**
 * 笔记列表：登录后的首页；顶部提供「课本朗读」入口，下方保留分页笔记。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, FlatList, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../api/client';
import { classesApi } from '../../api/classes';
import { notesApi } from '../../api/notes';
import type { ClassSummary, Note } from '../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  IconTile,
  NavBar,
  Page,
  SectionHeader,
} from '../../components/base';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';
import { formatDateTime } from '../../utils/format';

const PAGE_SIZE = 20;

export default function NotesScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [notes, setNotes] = useState<Note[]>([]);
  const [classes, setClasses] = useState<ClassSummary[]>([]);
  const [pageNumber, setPageNumber] = useState(1);
  const [totalPage, setTotalPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async (page: number, mode: 'reset' | 'append') => {
    if (mode === 'reset') {
      setError('');
    } else {
      setLoadingMore(true);
    }
    try {
      const result = await notesApi.list(page, PAGE_SIZE);
      setNotes((current) => (mode === 'reset' ? result.records : [...current, ...result.records]));
      setPageNumber(result.pageParam.pageNumber);
      setTotalPage(result.pageParam.totalPage);
    } catch (err) {
      if (mode === 'reset') {
        setError(errorMessage(err));
      } else {
        toast(errorMessage(err));
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
      setLoadingMore(false);
    }
  }, [toast]);

  useFocusEffect(
    useCallback(() => {
      setLoading(true);
      void load(1, 'reset');
      classesApi.list().then(setClasses).catch(() => undefined);
    }, [load]),
  );

  const refresh = () => {
    setRefreshing(true);
    void load(1, 'reset');
  };

  const loadMore = () => {
    if (loading || loadingMore || pageNumber >= totalPage) {
      return;
    }
    void load(pageNumber + 1, 'append');
  };

  const createNote = () => router.push('/notes/new');
  const openTextbooks = () => router.push('/textbooks');
  const openClasses = () => router.push('/classes');
  const pendingTotal = classes.reduce((sum, item) => sum + Number(item.pendingHomeworkCount || 0), 0);

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={<NavBar title="笔记" rightText="新建" onRight={createNote} />}
    >
      <FlatList
        data={loading || error ? [] : notes}
        keyExtractor={(item) => item.id}
        contentContainerStyle={styles.listContent}
        refreshing={refreshing}
        onRefresh={refresh}
        onEndReached={loadMore}
        onEndReachedThreshold={0.3}
        ListHeaderComponent={
          <>
            <Pressable testID="home-class-entry" onPress={openClasses}>
              <Card padding={16} style={styles.entryCard}>
                <IconTile icon="users" tone="blue" />
                <View style={styles.entryMain}>
                  <Text style={styles.entryTitle}>我的班级</Text>
                  <Text style={styles.entrySubtitle}>
                    {classes.length === 0
                      ? '加入班级，完成老师布置的听读背写作业'
                      : pendingTotal > 0
                        ? `${classes.length} 个班级 · ${pendingTotal} 份作业待完成`
                        : `${classes.length} 个班级 · 作业都完成了`}
                  </Text>
                </View>
                {pendingTotal > 0 ? <View style={styles.pendingDot} /> : null}
                <Text style={styles.chev}>›</Text>
              </Card>
            </Pressable>
            <Pressable testID="home-textbook-entry" onPress={openTextbooks}>
              <Card padding={16} style={styles.entryCard}>
                <IconTile icon="layers" tone="accent" />
                <View style={styles.entryMain}>
                  <Text style={styles.entryTitle}>课本朗读</Text>
                  <Text style={styles.entrySubtitle}>跟着课本练英语，读错立刻知道</Text>
                </View>
                <Text style={styles.chev}>›</Text>
              </Card>
            </Pressable>
            <SectionHeader title="我的笔记" />
          </>
        }
        ListEmptyComponent={
          loading ? (
            <View style={styles.center}>
              <ActivityIndicator color={tokens.colors.accent} />
            </View>
          ) : error ? (
            <ErrorState message={error} onRetry={() => load(1, 'reset')} />
          ) : (
            <View style={styles.emptyWrap}>
              <EmptyState
                title="还没有笔记"
                description="写下第一条笔记，验证登录、接口与数据库链路。"
                actionLabel="写第一条笔记"
                onAction={createNote}
                icon="script"
              />
            </View>
          )
        }
        renderItem={({ item }) => (
          <Pressable onPress={() => router.push(`/notes/${item.id}`)}>
            <Card padding={16} style={styles.noteCard}>
              <Text style={styles.noteTitle} numberOfLines={1}>
                {item.title}
              </Text>
              {item.content ? (
                <Text style={styles.noteContent} numberOfLines={2}>
                  {item.content}
                </Text>
              ) : null}
              <Text style={styles.noteMeta}>{formatDateTime(item.updatedAt)}</Text>
            </Card>
          </Pressable>
        )}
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
    listContent: { flexGrow: 1, paddingHorizontal: tokens.spacing.page, paddingBottom: 24, gap: 12 },
    entryCard: { flexDirection: 'row', alignItems: 'center', gap: 12 },
    entryMain: { flex: 1, gap: 3 },
    entryTitle: { fontSize: 15, fontWeight: '600', color: tokens.colors.fg },
    entrySubtitle: { fontSize: 12, lineHeight: 18, color: tokens.colors.fg3 },
    pendingDot: { width: 8, height: 8, borderRadius: 4, backgroundColor: tokens.colors.accent },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', paddingVertical: 56 },
    emptyWrap: { flex: 1, justifyContent: 'center', paddingVertical: 24 },
    noteCard: { gap: 8 },
    noteTitle: { fontSize: 15, fontWeight: '600', color: tokens.colors.fg },
    noteContent: { fontSize: 13, lineHeight: 21, color: tokens.colors.fg2 },
    noteMeta: { fontSize: 11, color: tokens.colors.fg3 },
    footer: { paddingVertical: 16 },
  });
}
