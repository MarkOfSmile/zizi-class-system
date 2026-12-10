/**
 * 笔记列表：登录后的首页，演示分页查询与详情跳转。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, FlatList, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../api/client';
import { notesApi } from '../../api/notes';
import type { Note } from '../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  NavBar,
  Page,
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

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={<NavBar title="笔记" rightText="新建" onRight={createNote} />}
    >
      {loading ? (
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      ) : error ? (
        <ErrorState message={error} onRetry={() => load(1, 'reset')} />
      ) : notes.length === 0 ? (
        <View style={styles.emptyWrap}>
          <EmptyState
            title="还没有笔记"
            description="写下第一条笔记，验证登录、接口与数据库链路。"
            actionLabel="写第一条笔记"
            onAction={createNote}
            icon="script"
          />
        </View>
      ) : (
        <FlatList
          data={notes}
          keyExtractor={(item) => item.id}
          contentContainerStyle={styles.listContent}
          refreshing={refreshing}
          onRefresh={refresh}
          onEndReached={loadMore}
          onEndReachedThreshold={0.3}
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
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    page: { flex: 1, paddingHorizontal: 0, paddingBottom: 0 },
    center: { flex: 1, alignItems: 'center', justifyContent: 'center' },
    emptyWrap: { flex: 1, justifyContent: 'center' },
    listContent: { paddingHorizontal: tokens.spacing.page, paddingBottom: 24, gap: 12 },
    noteCard: { gap: 8 },
    noteTitle: { fontSize: 15, fontWeight: '600', color: tokens.colors.fg },
    noteContent: { fontSize: 13, lineHeight: 21, color: tokens.colors.fg2 },
    noteMeta: { fontSize: 11, color: tokens.colors.fg3 },
    footer: { paddingVertical: 16 },
  });
}
