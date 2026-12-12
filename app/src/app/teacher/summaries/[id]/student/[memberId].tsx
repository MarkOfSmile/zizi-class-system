/**
 * 周汇总学生详情：本周作业、听/读/背逐词结果、书写照片与批改。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Image, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../../api/client';
import { resolveStorageUrl } from '../../../../../api/storage';
import { teacherApi } from '../../../../../api/teacher';
import type {
  SentenceResult,
  SummaryHomeworkSnapshot,
  SummaryStudentDetail,
} from '../../../../../api/types';
import {
  Card,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  SectionHeader,
  StatusTag,
} from '../../../../../components/base';
import { WordStatusText } from '../../../../../components/homework/WordStatusText';
import { useToast } from '../../../../../ui/feedback';
import { useTheme } from '../../../../../ui/theme';
import { formatWeekRange, summaryCellText, writingStatusText } from '../../../../../utils/week';
import { problemText } from '../../../../../utils/wordResult';

function statusTone(status: number) {
  if (status === 1) {
    return 'success' as const;
  }
  if (status === 0) {
    return 'danger' as const;
  }
  return 'neutral' as const;
}

function SentenceBlock({ sentence }: { sentence: SentenceResult }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const attempted = (sentence.attempts ?? 0) > 0;
  const words = sentence.bestWords?.length ? sentence.bestWords : sentence.words;
  const problems = sentence.bestProblemWords?.length ? sentence.bestProblemWords : sentence.problemWords;
  return (
    <View style={styles.sentenceBlock}>
      <Text style={styles.sentenceSeq}>第 {sentence.seq} 句</Text>
      {attempted ? (
        <WordStatusText words={words} fallback={sentence.text} style={styles.sentenceText} />
      ) : (
        <Text style={styles.emptyText}>未提交 · {sentence.text}</Text>
      )}
      {attempted ? (
        problems.length > 0 ? (
          <Text style={styles.problemText}>{problems.map((issue) => problemText(issue)).join('；')}</Text>
        ) : (
          <Text style={styles.okText}>本句全对</Text>
        )
      ) : null}
    </View>
  );
}

export default function SummaryStudentScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; memberId: string }>();
  const summaryId = typeof params.id === 'string' ? params.id : '';
  const memberId = typeof params.memberId === 'string' ? params.memberId : '';
  const [detail, setDetail] = useState<SummaryStudentDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [grading, setGrading] = useState(false);
  const photoReloadAtRef = useRef(0);

  const load = useCallback(async () => {
    setError('');
    try {
      setDetail(await teacherApi.summaries.studentDetail(summaryId, memberId));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [memberId, summaryId]);

  useEffect(() => {
    void load();
  }, [load]);

  /** 照片直链过期后图片加载失败：重新拉详情换新地址，30 秒内只重试一次避免循环。 */
  const reloadPhotos = useCallback(() => {
    const now = Date.now();
    if (now - photoReloadAtRef.current < 30_000) {
      return;
    }
    photoReloadAtRef.current = now;
    void load();
  }, [load]);

  const grade = async (homework: SummaryHomeworkSnapshot, passed: boolean) => {
    setGrading(true);
    try {
      await teacherApi.gradeWriting(homework.homeworkId, memberId, passed);
      toast(passed ? '已标记通过' : '已标记不通过');
      await load();
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setGrading(false);
    }
  };

  if (loading) {
    return <LoadingScreen text="正在加载学生详情…" />;
  }

  if (error || !detail) {
    return (
      <Page header={<NavBar title="学生详情" onBack={() => router.back()} />}>
        <ErrorState message={error || '学生详情加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const empty = detail.homeworks.length === 0;

  return (
    <Page
      header={
        <NavBar
          title={detail.displayName}
          subtitle={formatWeekRange(detail.weekStart, detail.weekEnd)}
          onBack={() => router.back()}
        />
      }
    >
      <Card padding={16} style={styles.overallCard}>
        <Text style={styles.overallLabel}>本周汇总</Text>
        <View style={styles.overallRow}>
          {[
            ['听', detail.listenStatus],
            ['读', detail.readStatus],
            ['背', detail.reciteStatus],
          ].map(([label, status]) => (
            <View key={String(label)} style={styles.overallItem}>
              <StatusTag tone={statusTone(Number(status))}>{String(label)}</StatusTag>
              <Text
                style={[
                  styles.overallValue,
                  Number(status) === 1 && styles.pass,
                  Number(status) === 0 && styles.fail,
                ]}
              >
                {summaryCellText(Number(status))}
              </Text>
            </View>
          ))}
        </View>
      </Card>

      {empty ? (
        <Card padding={16}>
          <Text style={styles.emptyText}>本周暂无提交</Text>
        </Card>
      ) : (
        detail.homeworks.map((homework) => (
          <View key={homework.homeworkId} style={styles.homeworkSection}>
            <SectionHeader title={homework.title} />
            <Card padding={14} style={styles.homeworkCard}>
              <Text style={styles.dueText}>截止 {homework.dueAt?.replace('T', ' ').slice(0, 16)}</Text>
              <View style={styles.taskHead}>
                <Text style={styles.taskLabel}>听</Text>
                <StatusTag
                  tone={
                    homework.listen.lessons.length === 0
                      ? 'neutral'
                      : homework.listen.status === 2
                        ? 'success'
                        : 'danger'
                  }
                >
                  {homework.listen.lessons.length === 0
                    ? '—'
                    : homework.listen.status === 2
                      ? '已完成'
                      : '未完成'}
                </StatusTag>
              </View>
              {homework.listen.lessons.map((lesson) => (
                <Text key={lesson.lessonSnapshotId} style={styles.listenRow}>
                  {lesson.title} · {lesson.completed ? '已听完' : `听到 ${Math.floor(lesson.listenedMs / 1000)} 秒`}
                </Text>
              ))}

              {homework.lessons.map((lesson) => (
                <View key={lesson.lessonSnapshotId} style={styles.lessonBlock}>
                  <View style={styles.taskHead}>
                    <Text style={styles.lessonTitle}>{lesson.title}</Text>
                    <View style={styles.lessonTags}>
                      <StatusTag tone={lesson.read.status === 2 ? 'success' : 'danger'}>
                        读 {lesson.read.status === 2 ? '✓' : '×'}
                      </StatusTag>
                      <StatusTag tone={lesson.recite.status === 2 ? 'success' : 'danger'}>
                        背 {lesson.recite.status === 2 ? '✓' : '×'}
                      </StatusTag>
                    </View>
                  </View>
                  {lesson.read.sentences.map((sentence) => (
                    <SentenceBlock key={`read-${sentence.seq}`} sentence={sentence} />
                  ))}
                  {lesson.recite.sentences.map((sentence) => (
                    <SentenceBlock key={`recite-${sentence.seq}`} sentence={sentence} />
                  ))}
                </View>
              ))}

              <View style={styles.writingBlock}>
                <View style={styles.taskHead}>
                  <Text style={styles.taskLabel}>写</Text>
                  <StatusTag
                    tone={
                      homework.writing.status === 2
                        ? 'success'
                        : homework.writing.status === 3
                          ? 'danger'
                          : 'neutral'
                    }
                  >
                    {writingStatusText(homework.writing.status)}
                  </StatusTag>
                </View>
                <View style={styles.photoGrid}>
                  {homework.writing.photos.map((photo) => (
                    <Image
                      key={`${photo.id}-${photo.expiresAt}`}
                      source={{ uri: resolveStorageUrl(photo.url) }}
                      style={styles.photo}
                      resizeMode="cover"
                      onError={reloadPhotos}
                    />
                  ))}
                </View>
                {homework.writing.status !== 0 ? (
                  <View style={styles.gradeRow}>
                    <SecondaryButton
                      title="不通过"
                      compact
                      disabled={grading}
                      onPress={() => void grade(homework, false)}
                      style={styles.gradeButton}
                    />
                    <PrimaryButton
                      title="通过"
                      compact
                      loading={grading}
                      onPress={() => void grade(homework, true)}
                      style={styles.gradeButton}
                    />
                  </View>
                ) : (
                  <Text style={styles.emptyText}>学生还没有提交书写照片</Text>
                )}
              </View>
            </Card>
          </View>
        ))
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    overallCard: { gap: 8 },
    overallLabel: { fontSize: 12, color: tokens.colors.fg3 },
    overallRow: { flexDirection: 'row', gap: 18 },
    overallItem: { flexDirection: 'row', alignItems: 'center', gap: 6 },
    overallValue: { fontSize: 18, fontWeight: '700', color: tokens.colors.fg3 },
    pass: { color: tokens.colors.success },
    fail: { color: tokens.colors.danger },
    emptyText: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg3 },
    homeworkSection: { gap: 6 },
    homeworkCard: { gap: 8 },
    dueText: { fontSize: 10.5, color: tokens.colors.fg3 },
    taskHead: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    taskLabel: { flex: 1, fontSize: 13, fontWeight: '600', color: tokens.colors.fg },
    listenRow: { fontSize: 12, color: tokens.colors.fg2 },
    lessonBlock: {
      gap: 6,
      marginTop: 4,
      paddingTop: 8,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    lessonTitle: { flex: 1, fontSize: 13, fontWeight: '600', color: tokens.colors.fg },
    lessonTags: { flexDirection: 'row', gap: 6 },
    sentenceBlock: {
      gap: 3,
      padding: 8,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    sentenceSeq: { fontSize: 10, color: tokens.colors.fg3 },
    sentenceText: { fontSize: 15, lineHeight: 23 },
    problemText: { fontSize: 11, lineHeight: 17, color: tokens.colors.danger },
    okText: { fontSize: 11, color: tokens.colors.success },
    writingBlock: {
      gap: 8,
      marginTop: 4,
      paddingTop: 8,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    photoGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    photo: {
      width: 96,
      height: 128,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    gradeRow: { flexDirection: 'row', gap: 10 },
    gradeButton: { flex: 1 },
  });
}
