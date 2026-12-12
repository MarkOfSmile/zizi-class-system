/**
 * 读/背任务：逐句录音、逐词 ✓/×、重录取最好一次与按项提交。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Linking,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { ApiError, errorMessage } from '../../../api/client';
import { studentHomeworksApi } from '../../../api/studentHomeworks';
import type {
  HomeworkDetail,
  HomeworkLessonSnapshot,
  HomeworkTaskState,
  SentenceResult,
} from '../../../api/types';
import {
  Card,
  Chip,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  StatusTag,
} from '../../../components/base';
import { WordStatusText } from '../../../components/homework/WordStatusText';
import { useSentenceRecorder, type RecordedClip } from '../../../media';
import { useConfirm, useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import { problemText } from '../../../utils/wordResult';

const MAX_RECORDING_MS = 20_000;

interface RecordingTarget {
  lessonId: string;
  seq: number;
  text: string;
}

export default function PracticeTaskScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; taskType?: string }>();
  const homeworkId = typeof params.id === 'string' ? params.id : '';
  const isRecite = params.taskType === 'RECITE';
  const taskType: 2 | 3 = isRecite ? 3 : 2;

  const [detail, setDetail] = useState<HomeworkDetail | null>(null);
  const [taskState, setTaskState] = useState<HomeworkTaskState | null>(null);
  const [results, setResults] = useState<Record<string, SentenceResult>>({});
  const [lessonId, setLessonId] = useState<string>('');
  const [seq, setSeq] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [evaluating, setEvaluating] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  /** 页面自身的录音状态：不依赖 expo-audio 状态刷新，保证停止按钮始终可见。 */
  const [recordingUi, setRecordingUi] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [detailResult, taskResult] = await Promise.all([
        studentHomeworksApi.detail(homeworkId),
        studentHomeworksApi.taskResults(homeworkId, taskType),
      ]);
      setDetail(detailResult);
      setTaskState(taskResult.task);
      const map: Record<string, SentenceResult> = {};
      taskResult.lessons.forEach((lesson) => {
        lesson.sentences.forEach((sentence) => {
          map[`${lesson.lessonSnapshotId}:${sentence.seq}`] = sentence;
        });
      });
      setResults(map);
      const firstLesson = detailResult.lessons[0];
      if (firstLesson) {
        setLessonId(firstLesson.id);
        setSeq(firstLesson.sentences[0]?.seq ?? 1);
      }
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [homeworkId, taskType]);

  useEffect(() => {
    void load();
  }, [load]);

  const currentLesson: HomeworkLessonSnapshot | null =
    detail?.lessons.find((lesson) => lesson.id === lessonId) ?? null;
  const currentSentence = currentLesson?.sentences.find((sentence) => sentence.seq === seq) ?? null;
  const currentKey = lessonId && currentSentence ? `${lessonId}:${seq}` : '';
  const currentResult = currentKey ? results[currentKey] : undefined;

  const evaluateRef = useRef<(clip: RecordedClip) => Promise<void>>(async () => undefined);
  const targetRef = useRef<RecordingTarget | null>(null);

  const {
    isRecording,
    elapsedMs,
    permissionDenied,
    error: recorderError,
    start: startRecorder,
    stop: stopRecorder,
    cancel: cancelRecorder,
    clearError,
  } = useSentenceRecorder({
    onAutoStop: (clip) => {
      setRecordingUi(false);
      void evaluateRef.current(clip);
    },
  });

  const evaluateClip = useCallback(async (clip: RecordedClip, target?: RecordingTarget) => {
    const activeTarget = target ?? targetRef.current;
    if (!detail || !activeTarget) {
      return;
    }
    setRecordingUi(false);
    setEvaluating(true);
    try {
      const result = await studentHomeworksApi.evaluate({
        homeworkId,
        taskType,
        lessonSnapshotId: activeTarget.lessonId,
        seq: activeTarget.seq,
        audioUri: clip.uri,
        audioName: clip.name,
        mimeType: clip.mimeType,
      });
      setResults((current) => ({
        ...current,
        [`${activeTarget.lessonId}:${activeTarget.seq}`]: result.sentence,
      }));
      setTaskState(result.task);
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.code === '18003') {
          toast('没听清，再试一次');
        } else if (err.code === '18002') {
          toast('评分服务暂时不可用，请重试');
        } else if (err.code === '18005') {
          toast('录音过长，请重试');
        } else {
          toast(errorMessage(err));
        }
      } else {
        toast(errorMessage(err));
      }
    } finally {
      targetRef.current = null;
      setEvaluating(false);
    }
  }, [detail, homeworkId, taskType, toast]);

  useEffect(() => {
    evaluateRef.current = evaluateClip;
  }, [evaluateClip]);

  useEffect(() => {
    if (!permissionDenied) {
      return;
    }
    let active = true;
    void confirm({
      title: '需要麦克风权限才能录音',
      message: '请在系统设置中允许「zizi英语」使用麦克风。',
      confirmText: '去设置',
      cancelText: '取消',
    }).then((confirmed) => {
      if (active && confirmed) {
        void Linking.openSettings();
      }
    });
    return () => {
      active = false;
    };
  }, [permissionDenied, confirm]);

  useEffect(() => {
    if (recorderError) {
      toast(recorderError);
      clearError();
    }
  }, [recorderError, clearError, toast]);

  const cancelRef = useRef(cancelRecorder);
  useEffect(() => {
    cancelRef.current = cancelRecorder;
  }, [cancelRecorder]);
  useEffect(() => () => {
    targetRef.current = null;
    setRecordingUi(false);
    void cancelRef.current();
  }, []);

  const startRecording = async () => {
    if (!currentLesson || !currentSentence || isRecording || recordingUi || evaluating) {
      return;
    }
    targetRef.current = { lessonId: currentLesson.id, seq: currentSentence.seq, text: currentSentence.text };
    // 先展示录音态，避免原生录音初始化延迟期间按钮无反馈。
    setRecordingUi(true);
    const started = await startRecorder();
    if (!started) {
      setRecordingUi(false);
      targetRef.current = null;
    }
  };

  const stopAndEvaluate = async () => {
    setRecordingUi(false);
    const clip = await stopRecorder();
    if (!clip) {
      targetRef.current = null;
      return;
    }
    await evaluateClip(clip);
  };

  const submit = async () => {
    if (submitting || isRecording || evaluating) {
      return;
    }
    setSubmitting(true);
    try {
      const result = await studentHomeworksApi.submitTask(homeworkId, taskType);
      setTaskState(result.task);
      toast(isRecite ? '背诵任务已提交' : '朗读任务已提交');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const switchLesson = (id: string) => {
    if (isRecording || evaluating) {
      return;
    }
    setLessonId(id);
    const lesson = detail?.lessons.find((item) => item.id === id);
    setSeq(lesson?.sentences[0]?.seq ?? 1);
  };

  const switchSentence = (nextSeq: number) => {
    if (isRecording || evaluating) {
      return;
    }
    setSeq(nextSeq);
  };

  if (loading) {
    return <LoadingScreen text="正在加载任务…" />;
  }

  if (error || !detail) {
    return (
      <Page header={<NavBar title={isRecite ? '背' : '读'} onBack={() => router.back()} />}>
        <ErrorState message={error || '任务加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const totalSentences = detail.lessons.reduce((sum, lesson) => sum + lesson.sentences.length, 0);
  const attempted = taskState?.attemptedSentences ?? 0;
  const submitted = taskState?.status === 2;
  const remainingSeconds = Math.max(0, Math.ceil((MAX_RECORDING_MS - elapsedMs) / 1000));
  const displayWords = currentResult?.words ?? [];
  const hideText = isRecite && !currentResult;
  const problems = currentResult?.problemWords ?? [];
  const bestProblems = currentResult?.bestProblemWords ?? [];

  return (
    <Page
      header={
        <NavBar
          title={isRecite ? '背诵' : '朗读'}
          subtitle={`${detail.title} · 已完成 ${attempted}/${totalSentences} 句`}
          onBack={() => router.back()}
        />
      }
      footer={
        <View style={styles.footer}>
          <Text style={styles.footerHint}>
            {submitted ? '已提交，继续重录会更新最好一次' : '每句都要录一次才能提交'}
          </Text>
          <PrimaryButton
            title={submitted ? '重新提交' : '提交本项'}
            onPress={() => void submit()}
            loading={submitting}
            disabled={isRecording || recordingUi || evaluating}
            block
          />
        </View>
      }
    >
      {submitted ? (
        <View style={styles.submittedBanner}>
          <StatusTag tone="success">已提交</StatusTag>
          <Text style={styles.submittedText}>提交后仍可重录，周汇总取每句最好一次。</Text>
        </View>
      ) : null}

      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.lessonChips}>
        {detail.lessons.map((lesson) => (
          <Chip
            key={lesson.id}
            label={lesson.title}
            active={lesson.id === lessonId}
            onPress={() => switchLesson(lesson.id)}
          />
        ))}
      </ScrollView>

      <Card padding={18} style={styles.currentCard}>
        <View style={styles.currentHead}>
          <Text style={styles.caption}>
            第 {seq} 句 / 共 {currentLesson?.sentences.length ?? 0} 句
          </Text>
          <StatusTag tone={currentResult?.bestProblemCount === 0 ? 'success' : 'neutral'}>
            {currentResult
              ? currentResult.bestProblemCount === 0
                ? '最好一次全对'
                : `最好一次 ${currentResult.bestProblemCount} 个问题`
              : hideText
                ? '未背诵'
                : '未评测'}
          </StatusTag>
        </View>

        {hideText ? (
          <View style={styles.hideBox}>
            <Text style={styles.hideTitle}>原文已隐藏</Text>
            <Text style={styles.hideHint}>先凭记忆背一遍，评测后会显示原文和逐词结果。</Text>
          </View>
        ) : (
          <WordStatusText
            words={displayWords}
            fallback={currentSentence?.text ?? ''}
            style={styles.sentenceText}
          />
        )}

        {currentResult ? (
          <>
            <View style={styles.tagRow}>
              <StatusTag>本句已评测 {currentResult.attempts ?? 0} 次</StatusTag>
              {currentResult.bestProblemCount !== null ? (
                <StatusTag tone={currentResult.bestProblemCount === 0 ? 'success' : 'danger'}>
                  最好一次 {currentResult.bestProblemCount} 个问题
                </StatusTag>
              ) : null}
            </View>
            {problems.map((issue, index) => (
              <Text key={`last-${issue.type}-${issue.word}-${index}`} style={styles.tipDanger}>
                {problemText(issue)}
              </Text>
            ))}
            {bestProblems.length > 0 && problems.length === 0 ? (
              <Text style={styles.tip}>
                最好一次问题词：{bestProblems.map((issue) => issue.word).join('、')}
              </Text>
            ) : null}
          </>
        ) : null}

        {isRecording || recordingUi ? (
          <View style={styles.recordArea}>
            <View style={styles.recordingLine}>
              <View style={styles.recordingDot} />
              <Text style={styles.recordingText}>正在录音</Text>
              <Text style={styles.countdown}>{remainingSeconds} 秒</Text>
            </View>
            <PrimaryButton title="停止并评分" onPress={() => void stopAndEvaluate()} block />
          </View>
        ) : evaluating ? (
          <View style={styles.evaluatingLine}>
            <ActivityIndicator color={tokens.colors.accent} />
            <Text style={styles.evaluatingText}>正在评分…</Text>
          </View>
        ) : (
          <View style={styles.actions}>
            <SecondaryButton
              title={currentResult ? '重录这一句' : '开始录音'}
              onPress={() => void startRecording()}
              block
            />
            <PrimaryButton
              title="下一句"
              onPress={() => {
                const list = currentLesson?.sentences ?? [];
                const index = list.findIndex((sentence) => sentence.seq === seq);
                if (index >= 0 && index < list.length - 1) {
                  switchSentence(list[index + 1].seq);
                }
              }}
              block
            />
          </View>
        )}
        <Text style={styles.hint}>录音满 20 秒会自动停止并评分。</Text>
      </Card>

      <Card padding={4}>
        <Text style={styles.listTitle}>本课句子</Text>
        {(currentLesson?.sentences ?? []).map((sentence) => {
          const result = results[`${lessonId}:${sentence.seq}`];
          const active = sentence.seq === seq;
          const failed = result && (result.bestProblemCount ?? 0) > 0;
          const hidden = isRecite && !result;
          return (
            <Pressable
              key={sentence.seq}
              onPress={() => switchSentence(sentence.seq)}
              style={({ pressed }) => [styles.sentenceRow, active && styles.sentenceRowActive, pressed && styles.pressed]}
            >
              <Text style={styles.sentenceSeq}>{sentence.seq}</Text>
              <Text style={styles.sentencePreview} numberOfLines={2}>
                {hidden ? '（背诵后显示）' : sentence.text}
              </Text>
              {result ? (
                <StatusTag tone={failed ? 'danger' : 'success'}>{failed ? '×' : '✓'}</StatusTag>
              ) : (
                <StatusTag>{isRecite ? '未背' : '未读'}</StatusTag>
              )}
            </Pressable>
          );
        })}
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    footer: {
      gap: 8,
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
    footerHint: { textAlign: 'center', fontSize: 11, color: tokens.colors.fg3 },
    submittedBanner: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 8,
      padding: 10,
      borderRadius: tokens.radius.item,
      backgroundColor: tokens.colors.successSoft,
    },
    submittedText: { flex: 1, fontSize: 11, lineHeight: 18, color: tokens.colors.success },
    lessonChips: { gap: 8, paddingVertical: 2 },
    currentCard: { gap: 12 },
    currentHead: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 10 },
    caption: { flex: 1, fontSize: 12, color: tokens.colors.fg3 },
    sentenceText: { fontSize: 24, lineHeight: 36, fontWeight: '600', color: tokens.colors.fg },
    hideBox: {
      minHeight: 92,
      alignItems: 'center',
      justifyContent: 'center',
      gap: 6,
      borderRadius: tokens.radius.item,
      backgroundColor: tokens.colors.surface2,
      paddingHorizontal: 16,
    },
    hideTitle: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg2 },
    hideHint: { fontSize: 11, lineHeight: 18, color: tokens.colors.fg3, textAlign: 'center' },
    tagRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
    tip: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg2 },
    tipDanger: { fontSize: 12, lineHeight: 19, color: tokens.colors.danger },
    recordArea: { gap: 10 },
    recordingLine: {
      minHeight: 40,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 8,
      paddingHorizontal: 12,
      borderRadius: tokens.radius.item,
      backgroundColor: tokens.colors.dangerSoft,
    },
    recordingDot: { width: 8, height: 8, borderRadius: 4, backgroundColor: tokens.colors.danger },
    recordingText: { flex: 1, fontSize: 13, fontWeight: '600', color: tokens.colors.danger },
    countdown: { fontSize: 15, fontWeight: '700', color: tokens.colors.danger },
    evaluatingLine: { minHeight: 44, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 10 },
    evaluatingText: { fontSize: 13, color: tokens.colors.fg2 },
    actions: { flexDirection: 'row', gap: 10 },
    hint: { fontSize: 10.5, color: tokens.colors.fg3, textAlign: 'center' },
    listTitle: { paddingHorizontal: 10, paddingVertical: 10, fontSize: 12, color: tokens.colors.fg3 },
    sentenceRow: {
      minHeight: 52,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 10,
      paddingVertical: 8,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    sentenceRowActive: { backgroundColor: tokens.colors.surface2 },
    pressed: { opacity: 0.85 },
    sentenceSeq: { width: 22, fontSize: 12, color: tokens.colors.fg3, fontVariant: ['tabular-nums'] },
    sentencePreview: { flex: 1, fontSize: 13, lineHeight: 19, color: tokens.colors.fg2 },
  });
}
