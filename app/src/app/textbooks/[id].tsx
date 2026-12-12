/**
 * 课文列表：按单元分组，未配示范音频的课文置灰。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  RefreshControl,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { errorMessage } from '../../api/client';
import { textbooksApi } from '../../api/textbooks';
import type { LessonSummary, TextbookDetail } from '../../api/types';
import { ensureTextCache } from '../../offline/resourceCache';
import {
  Card,
  EmptyState,
  ErrorState,
  NavBar,
  Page,
  StatusTag,
} from '../../components/base';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

interface UnitGroup {
  unitName: string;
  unitSort: number;
  lessons: LessonSummary[];
}

/** 同 unitName 归组，组间按 unitSort 升序。 */
function groupLessons(lessons: LessonSummary[]): UnitGroup[] {
  const groups = new Map<string, UnitGroup>();
  lessons.forEach((lesson) => {
    const existing = groups.get(lesson.unitName);
    if (existing) {
      existing.lessons.push(lesson);
      if (lesson.unitSort < existing.unitSort) {
        existing.unitSort = lesson.unitSort;
      }
      return;
    }
    groups.set(lesson.unitName, {
      unitName: lesson.unitName,
      unitSort: lesson.unitSort,
      lessons: [lesson],
    });
  });
  return Array.from(groups.values()).sort((left, right) => left.unitSort - right.unitSort);
}

export default function TextbookLessonsScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const textbookId = typeof params.id === 'string' ? params.id : '';
  const [detail, setDetail] = useState<TextbookDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const hasDetailRef = useRef(false);

  const load = useCallback(async (mode: 'initial' | 'refresh' = 'initial') => {
    if (!textbookId) {
      setError('课本 id 缺失');
      setLoading(false);
      return;
    }
    if (mode === 'refresh') {
      setRefreshing(true);
    } else {
      setLoading(true);
    }
    setError('');
    try {
      const result = await ensureTextCache(
        'textbook-lessons',
        textbookId,
        () => textbooksApi.lessons(textbookId),
      );
      setDetail(result);
      hasDetailRef.current = true;
    } catch (err) {
      if (mode === 'refresh' && hasDetailRef.current) {
        toast(errorMessage(err));
      } else {
        setError(errorMessage(err));
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [textbookId, toast]);

  useEffect(() => {
    void load();
  }, [load]);

  const groups = useMemo(() => groupLessons(detail?.lessons ?? []), [detail]);

  const openLesson = (lesson: LessonSummary) => {
    if (!lesson.audioReady) {
      toast('示范音频准备中');
      return;
    }
    router.push(`/lessons/${lesson.id}`);
  };

  const subtitle = detail
    ? `共 ${detail.unitCount} 个单元 / ${detail.lessonCount} 篇课文`
    : undefined;

  return (
    <Page
      header={
        <NavBar
          title={detail?.name ?? '课文列表'}
          subtitle={subtitle}
          onBack={() => router.back()}
        />
      }
      refreshControl={
        <RefreshControl
          refreshing={refreshing}
          onRefresh={() => void load('refresh')}
          tintColor={tokens.colors.accent}
          colors={[tokens.colors.accent]}
        />
      }
    >
      {loading ? (
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : !detail || groups.length === 0 ? (
        <EmptyState
          title="该课本还没有课文"
          description="管理员添加课文后就能在这里练习了。"
          icon="layers"
        />
      ) : (
        groups.map((group) => (
          <React.Fragment key={group.unitName}>
            <Text style={styles.unitName}>{group.unitName}</Text>
            <Card>
              {group.lessons.map((lesson, index) => (
                <Pressable
                  key={lesson.id}
                  testID={`lesson-row-${lesson.id}`}
                  onPress={() => openLesson(lesson)}
                  style={[
                    styles.lessonRow,
                    index > 0 && styles.lessonDivider,
                    !lesson.audioReady && styles.lessonOff,
                  ]}
                >
                  <View style={styles.lessonMain}>
                    <Text style={styles.lessonTitle} numberOfLines={1}>
                      {lesson.title}
                    </Text>
                    <Text style={styles.lessonMeta}>
                      {lesson.sentenceCount} 句 ·{' '}
                      {lesson.audioReady ? '已配示范音频' : '示范音频准备中'}
                    </Text>
                  </View>
                  <StatusTag tone={lesson.audioReady ? 'success' : 'neutral'}>
                    {lesson.audioReady ? '可以练' : '准备中'}
                  </StatusTag>
                </Pressable>
              ))}
            </Card>
          </React.Fragment>
        ))
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { alignItems: 'center', paddingVertical: 80 },
    unitName: {
      marginTop: 6,
      fontSize: 13,
      fontWeight: '600',
      color: tokens.colors.fg3,
      letterSpacing: 0.2,
    },
    lessonRow: {
      minHeight: 62,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
      paddingHorizontal: 16,
      paddingVertical: 12,
    },
    lessonDivider: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    lessonOff: { opacity: 0.55 },
    lessonMain: { flex: 1, gap: 4 },
    lessonTitle: { fontSize: 15, fontWeight: '600', color: tokens.colors.fg },
    lessonMeta: { fontSize: 12, color: tokens.colors.fg3 },
  });
}
