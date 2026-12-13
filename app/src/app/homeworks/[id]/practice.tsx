/**
 * 读/背任务：逐句端侧评测、逐词 ✓/×、重录取最好一次与按项提交。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  AppState,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { errorMessage } from '../../../api/client';
import {
  reportHomeworkSpeechResult,
  studentHomeworksApi,
} from '../../../api/studentHomeworks';
import {
  speechAttemptErrorMessage,
  SPEECH_NO_SPEECH_MESSAGE,
  SPEECH_UNAVAILABLE_MESSAGE,
  SPEECH_UNSUPPORTED_MESSAGE,
} from '../../../api/speech';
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
import {
  isRecordingTooShort,
  MAX_RECORDING_MS,
  shouldAutoStop,
  waitForSpeechStart,
} from '../../../hooks/usePracticeSession';
import {
  buildMockResult,
  getSpeechCredential,
  isSpeechSupported,
  useSpeechSession,
} from '../../../media/speech';
import type { SpeechRawResult } from '../../../media/speech';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import { problemText } from '../../../utils/wordResult';

interface RecordingTarget {
  lessonId: string;
  seq: number;
  text: string;
}

export default function PracticeTaskScreen() {
  const router = useRouter();
  const toast = useToast();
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
  const [preparing, setPreparing] = useState(false);
  const [recording, setRecording] = useState(false);
  const [evaluating, setEvaluating] = useState(false);
  const [elapsedMs, setElapsedMs] = useState(0);
  const [submitting, setSubmitting] = useState(false);

  const { start: startSpeech, stop: stopSpeech, cancel: cancelSpeech } = useSpeechSession();
  const targetRef = useRef<RecordingTarget | null>(null);
  const mountedRef = useRef(true);
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const startedAtRef = useRef(0);
  const stoppingRef = useRef(false);
  const autoStopFiredRef = useRef(false);
  /** 本次录音是否直接生成本地模拟结果（模拟凭证），不启动原生评测。 */
  const localMockRef = useRef(false);
  const stopAndEvaluateRef = useRef<() => Promise<void>>(async () => undefined);

  const clearTimer = useCallback(() => {
    if (timerRef.current !== null) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
  }, []);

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

  /** 丢弃本次录音：取消评测、清空目标，不计次数、不上报。 */
  const discardRecording = useCallback(() => {
    clearTimer();
    targetRef.current = null;
    localMockRef.current = false;
    stoppingRef.current = false;
    autoStopFiredRef.current = true;
    if (mountedRef.current) {
      setRecording(false);
      setPreparing(false);
      setEvaluating(false);
      setElapsedMs(0);
    }
    void cancelSpeech();
  }, [cancelSpeech, clearTimer]);

  const stopAndEvaluate = useCallback(async () => {
    if (stoppingRef.current) {
      return;
    }
    const target = targetRef.current;
    if (!target) {
      return;
    }
    stoppingRef.current = true;
    clearTimer();
    setRecording(false);
    setPreparing(false);
    setEvaluating(true);
    try {
      let raw: SpeechRawResult;
      if (localMockRef.current) {
        const durationMs = Math.max(0, Date.now() - startedAtRef.current);
        if (isRecordingTooShort(durationMs)) {
          toast(SPEECH_NO_SPEECH_MESSAGE);
          return;
        }
        raw = buildMockResult(target.text, durationMs, 'homework');
      } else {
        raw = await stopSpeech();
      }
      // 最好一次、问题词与任务进度全部以服务器返回为准。
      const result = await reportHomeworkSpeechResult(homeworkId, {
        taskType,
        lessonSnapshotId: target.lessonId,
        seq: target.seq,
        result: raw,
      });
      if (!mountedRef.current) {
        return;
      }
      setResults((current) => ({
        ...current,
        [`${target.lessonId}:${target.seq}`]: result.sentence,
      }));
      setTaskState(result.task);
    } catch (err) {
      const message = speechAttemptErrorMessage(err);
      if (message && mountedRef.current) {
        toast(message);
      }
    } finally {
      targetRef.current = null;
      localMockRef.current = false;
      stoppingRef.current = false;
      if (mountedRef.current) {
        setEvaluating(false);
        setElapsedMs(0);
      }
    }
  }, [clearTimer, homeworkId, stopSpeech, taskType, toast]);

  useEffect(() => {
    stopAndEvaluateRef.current = stopAndEvaluate;
  }, [stopAndEvaluate]);

  const beginRecording = useCallback(() => {
    startedAtRef.current = Date.now();
    autoStopFiredRef.current = false;
    stoppingRef.current = false;
    setElapsedMs(0);
    setRecording(true);
    clearTimer();
    timerRef.current = setInterval(() => {
      if (!mountedRef.current) {
        return;
      }
      const elapsed = Math.max(0, Date.now() - startedAtRef.current);
      setElapsedMs(elapsed);
      if (!autoStopFiredRef.current && shouldAutoStop(elapsed)) {
        autoStopFiredRef.current = true;
        void stopAndEvaluateRef.current();
      }
    }, 100);
  }, [clearTimer]);

  const startRecording = async () => {
    if (!currentLesson || !currentSentence || preparing || recording || evaluating) {
      return;
    }
    const target: RecordingTarget = {
      lessonId: currentLesson.id,
      seq: currentSentence.seq,
      text: currentSentence.text,
    };
    targetRef.current = target;
    setPreparing(true);
    try {
      const credential = await getSpeechCredential();
      if (!mountedRef.current || targetRef.current !== target) {
        return;
      }
      // 自动化测试的模拟凭证直接按录音时长生成结果，不启动采集；Android 仍不提供评测。
      const localMock = credential.mode === 'mock'
        && (Platform.OS === 'ios' || Platform.OS === 'web');
      if (!localMock && !isSpeechSupported()) {
        targetRef.current = null;
        toast(SPEECH_UNSUPPORTED_MESSAGE);
        return;
      }
      localMockRef.current = localMock;
      if (!localMock) {
        const started = await waitForSpeechStart(startSpeech({
          referenceText: target.text,
          credential,
          purpose: 'homework',
        }));
        if (!started) {
          // 原生采集迟迟起不来：停掉会话，按服务不可用处理，不计次数。
          void cancelSpeech();
          targetRef.current = null;
          if (mountedRef.current) {
            toast(SPEECH_UNAVAILABLE_MESSAGE);
          }
          return;
        }
        if (!mountedRef.current || targetRef.current !== target) {
          void cancelSpeech();
          return;
        }
      }
      beginRecording();
    } catch (err) {
      targetRef.current = null;
      const message = speechAttemptErrorMessage(err);
      if (message && mountedRef.current) {
        toast(message);
      }
    } finally {
      if (mountedRef.current) {
        setPreparing(false);
      }
    }
  };

  // 切后台/来电：取消录音并丢弃本次结果，已完成的逐句结果保留。
  useEffect(() => {
    const subscription = AppState.addEventListener('change', (nextState) => {
      if (nextState !== 'inactive' && nextState !== 'background') {
        return;
      }
      if (recording || preparing) {
        discardRecording();
      }
    });
    return () => subscription.remove();
  }, [recording, preparing, discardRecording]);

  const cancelSpeechRef = useRef(cancelSpeech);
  useEffect(() => {
    cancelSpeechRef.current = cancelSpeech;
  }, [cancelSpeech]);

  useEffect(() => {
    mountedRef.current = true;
    return () => {
      mountedRef.current = false;
      clearTimer();
      targetRef.current = null;
      void cancelSpeechRef.current();
    };
  }, [clearTimer]);

  const submit = async () => {
    if (submitting || preparing || recording || evaluating) {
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
    if (preparing || recording || evaluating) {
      return;
    }
    setLessonId(id);
    const lesson = detail?.lessons.find((item) => item.id === id);
    setSeq(lesson?.sentences[0]?.seq ?? 1);
  };

  const switchSentence = (nextSeq: number) => {
    if (preparing || recording || evaluating) {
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
            {submitted
              ? '已提交，继续重录会更新最好一次'
              : attempted === 0
                ? '至少完成 1 句后可提交'
                : `已完成 ${attempted}/${totalSentences} 句，可先提交；未完成句会按未完成计入周汇总`}
          </Text>
          <PrimaryButton
            title={submitted ? '重新提交' : '提交本项'}
            onPress={() => void submit()}
            loading={submitting}
            disabled={preparing || recording || evaluating || (!submitted && attempted === 0)}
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

        {recording ? (
          <View style={styles.recordArea}>
            <View style={styles.recordingLine}>
              <View style={styles.recordingDot} />
              <Text style={styles.recordingText}>正在录音</Text>
              <Text style={styles.countdown}>{remainingSeconds} 秒</Text>
            </View>
            <PrimaryButton title="停止并评分" onPress={() => void stopAndEvaluate()} block />
          </View>
        ) : preparing || evaluating ? (
          <View style={styles.evaluatingLine}>
            <ActivityIndicator color={tokens.colors.accent} />
            <Text style={styles.evaluatingText}>
              {preparing ? '正在准备…' : '正在评分…'}
            </Text>
          </View>
        ) : (
          <View style={styles.actions}>
            <View style={styles.actionItem}>
              <SecondaryButton
                title={currentResult ? '重录这一句' : '开始录音'}
                onPress={() => void startRecording()}
                block
              />
            </View>
            <View style={styles.actionItem}>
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
    actionItem: { flex: 1 },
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
