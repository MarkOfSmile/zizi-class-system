/**
 * 学生作业详情：听/读/背/写四项任务入口与进度。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { studentHomeworksApi } from '../../../api/studentHomeworks';
import type { HomeworkDetail } from '../../../api/types';
import {
  Card,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  SectionHeader,
  StatusTag,
} from '../../../components/base';
import { TaskRow } from '../../../components/homework/TaskRow';
import { useTheme } from '../../../ui/theme';
import { formatDateTime } from '../../../utils/format';
import { taskStatusText, writingStatusText } from '../../../utils/week';

export default function HomeworkDetailScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const homeworkId = typeof params.id === 'string' ? params.id : '';
  const [detail, setDetail] = useState<HomeworkDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setError('');
    try {
      setDetail(await studentHomeworksApi.detail(homeworkId));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [homeworkId]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  if (loading) {
    return <LoadingScreen text="正在加载作业…" />;
  }

  if (error || !detail) {
    return (
      <Page header={<NavBar title="作业详情" onBack={() => router.back()} />}>
        <ErrorState message={error || '作业加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const listenTotal = detail.listen.lessons.length;
  const listenDone = detail.listen.lessons.filter((lesson) => lesson.completed).length;
  const readTotal = detail.read.totalSentences;
  const reciteTotal = detail.recite.totalSentences;
  const audioLessons = detail.lessons.filter((lesson) => lesson.audioReady);

  return (
    <Page
      header={
        <NavBar
          title={detail.title}
          subtitle={detail.classNames.join(' · ')}
          onBack={() => router.back()}
        />
      }
    >
      <Card padding={16} style={styles.infoCard}>
        <Text style={styles.due}>截止 {formatDateTime(detail.dueAt)}</Text>
        <Text style={styles.label}>书写要求</Text>
        <Text style={styles.requirement}>{detail.writingRequirement}</Text>
        <View style={styles.tags}>
          <StatusTag>{detail.lessons.length} 篇课文</StatusTag>
          <StatusTag>{audioLessons.length} 篇有音频</StatusTag>
        </View>
      </Card>

      <SectionHeader title="作业任务" />
      <Card padding={2}>
        {listenTotal > 0 ? (
          <TaskRow
            title="听"
            subtitle={`已听完 ${listenDone}/${listenTotal} 篇`}
            statusText={detail.listen.status === 2 ? '已完成' : detail.listen.status === 1 ? '进行中' : '未开始'}
            tone={detail.listen.status === 2 ? 'success' : 'neutral'}
            onPress={() => router.push(`/homeworks/${homeworkId}/listen`)}
          />
        ) : null}
        <TaskRow
          title="读"
          subtitle={`${detail.read.attemptedSentences}/${readTotal} 句有结果`}
          statusText={taskStatusText(detail.read.status)}
          tone={detail.read.status === 2 ? 'success' : 'neutral'}
          onPress={() => router.push(`/homeworks/${homeworkId}/practice?taskType=READ`)}
        />
        <TaskRow
          title="背"
          subtitle={`${detail.recite.attemptedSentences}/${reciteTotal} 句有结果`}
          statusText={taskStatusText(detail.recite.status)}
          tone={detail.recite.status === 2 ? 'success' : 'neutral'}
          onPress={() => router.push(`/homeworks/${homeworkId}/practice?taskType=RECITE`)}
        />
        <TaskRow
          title="写"
          subtitle={`${detail.writing.photos.length} 张照片`}
          statusText={writingStatusText(detail.writing.status)}
          tone={
            detail.writing.status === 2
              ? 'success'
              : detail.writing.status === 3
                ? 'danger'
                : 'neutral'
          }
          onPress={() => router.push(`/homeworks/${homeworkId}/writing`)}
        />
      </Card>

      <SectionHeader title="课文" />
      <Card padding={4}>
        {detail.lessons.map((lesson) => (
          <View key={lesson.id} style={styles.lessonRow}>
            <View style={styles.lessonMain}>
              <Text style={styles.lessonTitle} numberOfLines={1}>
                {lesson.title}
              </Text>
              <Text style={styles.lessonMeta}>
                {lesson.unitName} · {lesson.sentences.length} 句
              </Text>
            </View>
            <StatusTag tone={lesson.audioReady ? 'accent' : 'neutral'}>
              {lesson.audioReady ? '有音频' : '无音频'}
            </StatusTag>
          </View>
        ))}
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    infoCard: { gap: 8 },
    due: { fontSize: 12, color: tokens.colors.fg2 },
    label: { marginTop: 4, fontSize: 11, color: tokens.colors.fg3 },
    requirement: { fontSize: 14, lineHeight: 22, color: tokens.colors.fg },
    tags: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
    lessonRow: {
      minHeight: 54,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 12,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    lessonMain: { flex: 1, gap: 3 },
    lessonTitle: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    lessonMeta: { fontSize: 11, color: tokens.colors.fg3 },
  });
}
