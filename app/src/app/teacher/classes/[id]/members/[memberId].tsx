/**
 * 老师查看班级学生的作业提交情况与提交内容：听/读/背/写逐项状态、逐句结果与书写照片。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Image, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../../api/client';
import { resolveStorageUrl } from '../../../../../api/storage';
import { teacherApi } from '../../../../../api/teacher';
import type {
  ClassStudentDetail,
  ClassStudentHomework,
  SentenceResult,
} from '../../../../../api/types';
import {
  Card,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  StatusTag,
} from '../../../../../components/base';
import { WordStatusText } from '../../../../../components/homework/WordStatusText';
import { useTheme } from '../../../../../ui/theme';
import { formatDateTime } from '../../../../../utils/format';
import { taskStatusText, writingStatusText } from '../../../../../utils/week';
import { problemText } from '../../../../../utils/wordResult';

function listenStatusText(status: number): string {
  if (status === 2) {
    return '已听完';
  }
  if (status === 1) {
    return '进行中';
  }
  return '未开始';
}

function SentenceBlock({ sentence }: { sentence: SentenceResult }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const attempted = (sentence.attempts ?? 0) > 0;
  const words = sentence.bestWords?.length ? sentence.bestWords : sentence.words;
  const problems = sentence.bestProblemWords?.length
    ? sentence.bestProblemWords
    : sentence.problemWords;
  return (
    <View style={styles.sentenceBlock}>
      <Text style={styles.sentenceSeq}>第 {sentence.seq} 句</Text>
      {attempted ? (
        <WordStatusText words={words} fallback={sentence.text} style={styles.sentenceText} />
      ) : (
        <Text style={styles.emptySentence}>未提交 · {sentence.text}</Text>
      )}
      {attempted ? (
        problems.length > 0 ? (
          <Text style={styles.problemText}>
            {problems.map((issue) => problemText(issue)).join('；')}
          </Text>
        ) : (
          <Text style={styles.okText}>本句全对</Text>
        )
      ) : null}
    </View>
  );
}

export default function ClassMemberSubmissionsScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; memberId: string }>();
  const classId = typeof params.id === 'string' ? params.id : '';
  const memberId = typeof params.memberId === 'string' ? params.memberId : '';
  const [detail, setDetail] = useState<ClassStudentDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const photoReloadAtRef = useRef(0);

  const load = useCallback(async () => {
    setError('');
    try {
      setDetail(await teacherApi.classes.memberSubmissions(classId, memberId));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [classId, memberId]);

  useEffect(() => {
    void load();
  }, [load]);

  const reloadPhotos = useCallback(() => {
    const now = Date.now();
    if (now - photoReloadAtRef.current < 30_000) {
      return;
    }
    photoReloadAtRef.current = now;
    void load();
  }, [load]);

  if (loading) {
    return <LoadingScreen text="正在加载学生提交…" />;
  }

  if (error || !detail) {
    return (
      <Page header={<NavBar title="学生提交" onBack={() => router.back()} />}>
        <ErrorState message={error || '学生提交加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  return (
    <Page
      header={
        <NavBar
          title={detail.displayName}
          subtitle={`${detail.className} · ${detail.joined ? '已加入' : '待加入'}`}
          onBack={() => router.back()}
        />
      }
    >
      {!detail.joined ? (
        <Card padding={16}>
          <Text style={styles.emptyText}>该学生尚未加入班级，暂无提交记录。</Text>
        </Card>
      ) : detail.homeworks.length === 0 ? (
        <Card padding={16}>
          <Text style={styles.emptyText}>该学生还没有可提交的作业。</Text>
        </Card>
      ) : (
        detail.homeworks.map((homework) => (
          <HomeworkSubmissionCard
            key={homework.homeworkId}
            homework={homework}
            styles={styles}
            onPhotoError={reloadPhotos}
          />
        ))
      )}
    </Page>
  );
}

function HomeworkSubmissionCard({
  homework,
  styles,
  onPhotoError,
}: {
  homework: ClassStudentHomework;
  styles: ReturnType<typeof createStyles>;
  onPhotoError: () => void;
}) {
  const readAttempted = homework.read.task?.attemptedSentences ?? 0;
  const readTotal = homework.read.task?.totalSentences ?? 0;
  const reciteAttempted = homework.recite.task?.attemptedSentences ?? 0;
  const reciteTotal = homework.recite.task?.totalSentences ?? 0;
  return (
    <Card padding={16} style={styles.homeworkCard}>
      <View style={styles.homeworkHead}>
        <Text style={styles.homeworkTitle} numberOfLines={2}>
          {homework.title}
        </Text>
        <StatusTag
          tone={
            homework.writing.status === 2
              ? 'success'
              : homework.writing.status === 3
                ? 'danger'
                : 'neutral'
          }
        >
          写 {writingStatusText(homework.writing.status)}
        </StatusTag>
      </View>
      <Text style={styles.homeworkMeta}>
        发布 {formatDateTime(homework.publishedAt)} · 截止 {formatDateTime(homework.dueAt)}
      </Text>

      <View style={styles.statusRow}>
        <StatusTag tone={homework.listen.status === 2 ? 'success' : 'neutral'}>
          听 {listenStatusText(homework.listen.status)}
        </StatusTag>
        <StatusTag tone={homework.read.task?.status === 2 ? 'success' : 'neutral'}>
          读 {taskStatusText(homework.read.task?.status ?? 0)} {readAttempted}/{readTotal} 句
        </StatusTag>
        <StatusTag tone={homework.recite.task?.status === 2 ? 'success' : 'neutral'}>
          背 {taskStatusText(homework.recite.task?.status ?? 0)} {reciteAttempted}/{reciteTotal} 句
        </StatusTag>
      </View>

      {homework.listen.lessons.length > 0 ? (
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>听力</Text>
          {homework.listen.lessons.map((lesson) => (
            <View key={lesson.lessonSnapshotId} style={styles.listenRow}>
              <Text style={styles.listenTitle} numberOfLines={1}>
                {lesson.title}
              </Text>
              <Text style={styles.listenState}>
                {lesson.completed
                  ? '已听完'
                  : lesson.listenedMs > 0
                    ? `已听 ${Math.round(lesson.listenedMs / 1000)} 秒`
                    : '未开始'}
              </Text>
            </View>
          ))}
        </View>
      ) : null}

      {homework.read.lessons.length > 0 ? (
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>朗读</Text>
          {homework.read.lessons.map((lesson) => (
            <View key={`read-${lesson.lessonSnapshotId}`} style={styles.lessonBlock}>
              <Text style={styles.lessonTitle}>{lesson.title}</Text>
              {lesson.sentences.map((sentence) => (
                <SentenceBlock key={`read-${lesson.lessonSnapshotId}-${sentence.seq}`} sentence={sentence} />
              ))}
            </View>
          ))}
        </View>
      ) : null}

      {homework.recite.lessons.length > 0 ? (
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>背诵</Text>
          {homework.recite.lessons.map((lesson) => (
            <View key={`recite-${lesson.lessonSnapshotId}`} style={styles.lessonBlock}>
              <Text style={styles.lessonTitle}>{lesson.title}</Text>
              {lesson.sentences.map((sentence) => (
                <SentenceBlock
                  key={`recite-${lesson.lessonSnapshotId}-${sentence.seq}`}
                  sentence={sentence}
                />
              ))}
            </View>
          ))}
        </View>
      ) : null}

      <View style={styles.section}>
        <Text style={styles.sectionTitle}>书写</Text>
        {homework.writing.photos.length > 0 ? (
          <View style={styles.photoGrid}>
            {homework.writing.photos.map((photo) => (
              <Image
                key={`${photo.id}-${photo.expiresAt}`}
                source={{ uri: resolveStorageUrl(photo.url) }}
                style={styles.photo}
                resizeMode="cover"
                onError={onPhotoError}
              />
            ))}
          </View>
        ) : (
          <Text style={styles.emptyText}>未提交书写照片</Text>
        )}
        {homework.writing.status === 3 ? (
          <Text style={styles.rejectText}>老师已标记不通过，等待学生订正后重新提交。</Text>
        ) : null}
      </View>
    </Card>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    homeworkCard: { gap: 10 },
    homeworkHead: { flexDirection: 'row', alignItems: 'flex-start', gap: 10 },
    homeworkTitle: { flex: 1, fontSize: 16, fontWeight: '600', lineHeight: 23, color: tokens.colors.fg },
    homeworkMeta: { fontSize: 10.5, color: tokens.colors.fg3 },
    statusRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
    section: { gap: 8, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: tokens.colors.line, paddingTop: 10 },
    sectionTitle: { fontSize: 13, fontWeight: '700', color: tokens.colors.fg },
    listenRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    listenTitle: { flex: 1, fontSize: 12, color: tokens.colors.fg2 },
    listenState: { fontSize: 11, color: tokens.colors.fg3 },
    lessonBlock: { gap: 6 },
    lessonTitle: { fontSize: 12, fontWeight: '600', color: tokens.colors.fg2 },
    sentenceBlock: { gap: 3, paddingVertical: 4 },
    sentenceSeq: { fontSize: 10, color: tokens.colors.fg3 },
    sentenceText: { fontSize: 14, lineHeight: 21 },
    emptySentence: { fontSize: 13, lineHeight: 20, color: tokens.colors.fg3 },
    problemText: { fontSize: 11, lineHeight: 17, color: tokens.colors.danger },
    okText: { fontSize: 11, lineHeight: 17, color: tokens.colors.success },
    photoGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    photo: {
      width: 96,
      height: 128,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    emptyText: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg3 },
    rejectText: { fontSize: 11, lineHeight: 17, color: tokens.colors.danger },
  });
}
