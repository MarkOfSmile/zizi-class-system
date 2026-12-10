/**
 * 课本详情：按单元分组查看课文，进入课文编辑或添加课文。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../api/client';
import { adminApi } from '../../../../api/admin';
import type { LessonSummary, TextbookDetail } from '../../../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  LoadingBlock,
  NavBar,
  Page,
  SecondaryButton,
  SectionHeader,
} from '../../../../components/base';
import { NavAction } from '../../../../components/admin/NavAction';
import { firstParam } from '../../../../components/admin/nav';
import { useTheme } from '../../../../ui/theme';

interface LessonGroup {
  key: string;
  unitSort: number;
  unitName: string;
  lessons: LessonSummary[];
}

export default function AdminTextbookDetailScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id?: string | string[] }>();
  const textbookId = firstParam(params.id);
  const [textbook, setTextbook] = useState<TextbookDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const loadedIdRef = useRef<string | null>(null);

  const load = useCallback(async () => {
    if (!textbookId) {
      setError('课本信息缺失，请返回重试');
      setLoading(false);
      return;
    }
    const showLoading = loadedIdRef.current !== textbookId;
    if (showLoading) {
      setLoading(true);
    }
    setError('');
    try {
      const result = await adminApi.textbooks.detail(textbookId);
      setTextbook(result);
      loadedIdRef.current = textbookId;
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [textbookId]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  const groups = useMemo<LessonGroup[]>(() => {
    if (!textbook) {
      return [];
    }
    const sorted = [...textbook.lessons].sort((left, right) => left.unitSort - right.unitSort);
    const result: LessonGroup[] = [];
    sorted.forEach((lesson) => {
      const current = result[result.length - 1];
      if (current && current.unitSort === lesson.unitSort && current.unitName === lesson.unitName) {
        current.lessons.push(lesson);
        return;
      }
      result.push({
        key: `${lesson.unitSort}-${lesson.unitName}-${result.length}`,
        unitSort: lesson.unitSort,
        unitName: lesson.unitName,
        lessons: [lesson],
      });
    });
    return result;
  }, [textbook]);

  const addLesson = () => {
    if (!textbook) {
      return;
    }
    router.push(`/admin/lessons/new?textbookId=${textbook.id}`);
  };

  const editTextbook = () => {
    if (!textbook) {
      return;
    }
    router.push(`/admin/textbooks/${textbook.id}/edit`);
  };

  const subtitle = textbook
    ? `共 ${textbook.unitCount} 个单元 / ${textbook.lessonCount} 篇课文`
    : undefined;

  return (
    <Page
      header={
        <NavBar
          title={textbook?.name ?? '课本详情'}
          subtitle={subtitle}
          onBack={() => router.back()}
          rightNode={
            <NavAction
              label="添加课文"
              onPress={addLesson}
              disabled={!textbook}
              testID="admin-lesson-create"
              accessibilityLabel="添加课文"
            />
          }
        />
      }
    >
      {loading ? (
        <LoadingBlock text="正在加载课本…" />
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : textbook ? (
        <>
          {groups.length === 0 ? (
            <EmptyState
              title="还没有课文，点右上角添加。"
              description="添加课文并配上示范音频后，学生就能跟读练习。"
              icon="script"
            />
          ) : (
            groups.map((group) => (
              <View key={group.key} style={styles.group}>
                <SectionHeader title={`Unit ${group.unitSort} · ${group.unitName}`} />
                <Card>
                  {group.lessons.map((lesson, index) => {
                    const audioText = lesson.audioReady ? '示范音频已配' : '未配示范音频';
                    return (
                      <Pressable
                        key={lesson.id}
                        onPress={() => router.push(`/admin/lessons/${lesson.id}`)}
                        testID={`admin-lesson-row-${lesson.id}`}
                        accessibilityRole="button"
                        accessibilityLabel={`编辑课文${lesson.title}`}
                        style={[styles.lessonRow, index > 0 && styles.rowDivider]}
                      >
                        <View style={styles.lessonInfo}>
                          <Text style={styles.lessonTitle} numberOfLines={1}>
                            {lesson.title}
                          </Text>
                          <Text style={[styles.lessonMeta, !lesson.audioReady && styles.metaMuted]}>
                            {lesson.sentenceCount} 句 · {audioText}
                          </Text>
                        </View>
                        <Text style={styles.editText}>编辑</Text>
                      </Pressable>
                    );
                  })}
                </Card>
              </View>
            ))
          )}

          <View testID="admin-textbook-edit" style={styles.editButton}>
            <SecondaryButton title="编辑课本" onPress={editTextbook} block />
          </View>
        </>
      ) : null}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    group: { gap: tokens.spacing.gap },
    lessonRow: {
      minHeight: 62,
      flexDirection: 'row',
      alignItems: 'center',
      gap: tokens.spacing.gap12,
      paddingHorizontal: tokens.spacing.page,
      paddingVertical: tokens.spacing.gap12,
    },
    rowDivider: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    lessonInfo: { flex: 1, minWidth: 0, gap: 4 },
    lessonTitle: { fontSize: 14.5, fontWeight: '600', color: tokens.colors.fg },
    lessonMeta: { fontSize: 11.5, color: tokens.colors.fg2 },
    metaMuted: { color: tokens.colors.fg3 },
    editText: { fontSize: 12.5, fontWeight: '600', color: tokens.colors.accent },
    editButton: { marginTop: tokens.spacing.gap },
  });
}
