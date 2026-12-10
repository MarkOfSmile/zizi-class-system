/**
 * 课本管理：管理员查看全部课本并进入详情或新建。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { adminApi } from '../../../api/admin';
import type { Textbook } from '../../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  NavBar,
  Page,
  SkeletonList,
} from '../../../components/base';
import { NavAction } from '../../../components/admin/NavAction';
import { useTheme } from '../../../ui/theme';

export default function AdminTextbooksScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [textbooks, setTextbooks] = useState<Textbook[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const loadedRef = useRef(false);

  const load = useCallback(async (showLoading: boolean) => {
    if (showLoading) {
      setLoading(true);
    }
    setError('');
    try {
      const result = await adminApi.textbooks.list();
      setTextbooks(result);
      loadedRef.current = true;
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load(!loadedRef.current);
    }, [load]),
  );

  const create = () => router.push('/admin/textbooks/new');

  const retry = () => {
    void load(true);
  };

  return (
    <Page
      header={
        <NavBar
          title="课本管理"
          onBack={() => router.back()}
          rightNode={
            <NavAction
              label="新建"
              onPress={create}
              testID="admin-textbook-create"
              accessibilityLabel="新建课本"
            />
          }
        />
      }
    >
      {loading ? (
        <SkeletonList rows={4} />
      ) : error ? (
        <ErrorState message={error} onRetry={retry} />
      ) : textbooks.length === 0 ? (
        <EmptyState
          title="还没有课本"
          description="点右上角新建一本课本，再添加课文和示范音频。"
          actionLabel="新建课本"
          onAction={create}
          icon="layers"
        />
      ) : (
        <View testID="admin-textbooks-list" style={styles.list}>
          {textbooks.map((textbook) => (
            <Card key={textbook.id}>
              <Pressable
                onPress={() => router.push(`/admin/textbooks/${textbook.id}`)}
                testID={`admin-textbook-row-${textbook.id}`}
                accessibilityRole="button"
                accessibilityLabel={`管理${textbook.name}`}
                style={styles.bookRow}
              >
                <View style={styles.bookInfo}>
                  <Text style={styles.bookName} numberOfLines={1}>
                    {textbook.name}
                  </Text>
                  <Text style={styles.bookMeta}>
                    共 {textbook.unitCount} 个单元 / {textbook.lessonCount} 篇课文
                  </Text>
                </View>
                <Text style={styles.chevron}>›</Text>
              </Pressable>
            </Card>
          ))}
          <Text style={styles.footnote}>
            删除课本或课文后，学生已有的朗读记录仍会保留。
          </Text>
        </View>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    list: { gap: tokens.spacing.gap },
    bookRow: {
      minHeight: 72,
      flexDirection: 'row',
      alignItems: 'center',
      gap: tokens.spacing.gap12,
      paddingHorizontal: tokens.spacing.page,
      paddingVertical: tokens.spacing.gap12,
    },
    bookInfo: { flex: 1, minWidth: 0, gap: 5 },
    bookName: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg },
    bookMeta: { fontSize: 12, color: tokens.colors.fg3 },
    chevron: { fontSize: 22, color: tokens.colors.fg3, marginTop: -2 },
    footnote: {
      marginTop: tokens.spacing.gap,
      paddingHorizontal: 2,
      fontSize: 11,
      lineHeight: 18,
      color: tokens.colors.fg3,
    },
  });
}
