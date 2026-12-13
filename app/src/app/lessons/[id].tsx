/**
 * 跟读页：示范音频按版本离线缓存，录音在本机评测后只上报结果。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  AppState,
  Modal,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { errorMessage } from '../../api/client';
import { fetchLessonAudio, lessonsApi } from '../../api/lessons';
import { recordsApi } from '../../api/records';
import {
  parseReadingResult,
  speechAttemptErrorMessage,
  SPEECH_NO_SPEECH_MESSAGE,
  SPEECH_UNAVAILABLE_MESSAGE,
  SPEECH_UNSUPPORTED_MESSAGE,
} from '../../api/speech';
import type { LessonDetail, ReadingRecordDetail, WordIssue } from '../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  Icon,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  SectionHeader,
  StatusTag,
} from '../../components/base';
import { SentenceRow, WordHighlight } from '../../components/reading/WordHighlight';
import {
  extraCountText,
  isRecordingTooShort,
  MAX_ATTEMPTS,
  MAX_RECORDING_MS,
  shouldAutoStop,
  usePracticeSession,
  waitForSpeechStart,
} from '../../hooks/usePracticeSession';
import { useDemoAudio, type DemoAudioSource } from '../../media';
import {
  buildMockResult,
  getSpeechCredential,
  isSpeechSupported,
  useSpeechSession,
} from '../../media/speech';
import type { SpeechRawResult } from '../../media/speech';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

interface RecordingTarget {
  seq: number;
  text: string;
}

/** 一次成功评测：分数、错词与多读处数。 */
interface AttemptEvaluation {
  score: number;
  errorWords: WordIssue[];
  extraCount: number;
}

function issueTip(issue: WordIssue): string {
  if (issue.type === 'MISSING') {
    return `漏读了「${issue.word}」`;
  }
  if (issue.type === 'EXTRA') {
    return `多读了「${issue.word}」`;
  }
  return `「${issue.word}」读错了，再读一遍试试`;
}

function countIssues(errorWords: WordIssue[]) {
  return errorWords.reduce(
    (counts, issue) => {
      if (issue.type === 'MISSING') {
        counts.missing += 1;
      } else if (issue.type === 'EXTRA') {
        counts.extra += 1;
      } else {
        counts.misread += 1;
      }
      return counts;
    },
    { misread: 0, missing: 0, extra: 0 },
  );
}

export default function LessonPracticeScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const lessonId = typeof params.id === 'string' ? params.id : '';

  const [lesson, setLesson] = useState<LessonDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [preparing, setPreparing] = useState(false);
  const [recording, setRecording] = useState(false);
  const [evaluating, setEvaluating] = useState(false);
  const [elapsedMs, setElapsedMs] = useState(0);
  const [saving, setSaving] = useState(false);
  const [lastAttempts, setLastAttempts] = useState<Record<number, AttemptEvaluation>>({});
  const [resultRecord, setResultRecord] = useState<ReadingRecordDetail | null>(null);

  const {
    results,
    currentSeq,
    total,
    currentResult,
    practicedCount,
    canAdvance,
    recordSuccess,
    setCurrent,
    advance,
  } = usePracticeSession(lesson?.sentences.length ?? 0);

  const audioSource: DemoAudioSource | null = lessonId && lesson?.audioReady
    ? {
      // 旧数据没有 audioVersion 时退回课文 id，至少保证同一次安装内不重复下载。
      audioVersion: lesson.audioVersion ?? lesson.id,
      loadLink: async () => {
        const link = await fetchLessonAudio(lesson.id);
        return {
          url: link.url,
          size: link.size,
          contentType: link.contentType,
          fileName: link.fileName,
        };
      },
    }
    : null;

  const {
    playing: demoPlaying,
    playRange,
    stop: stopDemo,
    error: demoError,
    ready: demoReady,
    downloading: demoDownloading,
    downloadPercent,
    retry: retryDemo,
  } = useDemoAudio(audioSource);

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
    if (!lessonId) {
      setError('课文 id 缺失');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const result = await lessonsApi.detail(lessonId);
      setLesson(result);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [lessonId]);

  useEffect(() => {
    void load();
  }, [load]);

  const currentSentence = useMemo(
    () => lesson?.sentences.find((sentence) => sentence.seq === currentSeq) ?? null,
    [lesson, currentSeq],
  );

  /** 丢弃本次录音：取消评测、清空目标，不计遍数、不上报。 */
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
        raw = buildMockResult(target.text, durationMs, 'reading');
      } else {
        raw = await stopSpeech();
      }
      const parsed = await parseReadingResult(target.text, raw);
      if (!mountedRef.current) {
        return;
      }
      recordSuccess(target.seq, { score: parsed.score, errorWords: parsed.errorWords });
      setLastAttempts((current) => ({
        ...current,
        [target.seq]: {
          score: parsed.score,
          errorWords: parsed.errorWords,
          extraCount: parsed.extraCount,
        },
      }));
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
  }, [clearTimer, recordSuccess, stopSpeech, toast]);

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
    if (!currentSentence || recording || preparing || evaluating) {
      return;
    }
    const attempts = currentResult?.attempts ?? 0;
    if (attempts >= MAX_ATTEMPTS) {
      toast('本句已达练习上限');
      return;
    }
    stopDemo();
    const target: RecordingTarget = { seq: currentSentence.seq, text: currentSentence.text };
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
          purpose: 'reading',
        }));
        if (!started) {
          // 原生采集迟迟起不来：停掉会话，按服务不可用处理，不记遍数。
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

  const playRangeRef = useRef(playRange);
  useEffect(() => {
    playRangeRef.current = playRange;
  }, [playRange]);

  // 音频准备好后自动播放当前句示范；下载完成时即第 1 句，已缓存时立即可播。
  const autoPlayedKeyRef = useRef<string | null>(null);
  useEffect(() => {
    if (!demoReady || !lesson || !currentSentence) {
      return;
    }
    if (currentSentence.startMs === null || currentSentence.endMs === null) {
      return;
    }
    const key = `${lesson.id}:${currentSentence.seq}`;
    if (autoPlayedKeyRef.current === key) {
      return;
    }
    autoPlayedKeyRef.current = key;
    playRangeRef.current(currentSentence.startMs, currentSentence.endMs);
  }, [demoReady, lesson, currentSentence]);

  useEffect(() => {
    if (demoError) {
      toast(demoError);
    }
  }, [demoError, toast]);

  // 切后台/来电：取消录音并丢弃本次结果，已练成绩保留。
  useEffect(() => {
    const subscription = AppState.addEventListener('change', (nextState) => {
      if (nextState !== 'inactive' && nextState !== 'background') {
        return;
      }
      if (recording || preparing) {
        discardRecording();
      }
      stopDemo();
    });
    return () => subscription.remove();
  }, [recording, preparing, discardRecording, stopDemo]);

  // 卸载清理使用最新引用，避免播放器随音频源重建时误触发清理。
  const cancelSpeechRef = useRef(cancelSpeech);
  const stopDemoRef = useRef(stopDemo);
  useEffect(() => {
    cancelSpeechRef.current = cancelSpeech;
    stopDemoRef.current = stopDemo;
  }, [cancelSpeech, stopDemo]);

  // 离开页面：取消录音、停止播放，不提交记录。
  useEffect(() => {
    mountedRef.current = true;
    return () => {
      mountedRef.current = false;
      clearTimer();
      targetRef.current = null;
      void cancelSpeechRef.current();
      stopDemoRef.current();
    };
  }, [clearTimer]);

  const playDemo = () => {
    if (!lesson?.audioReady || !currentSentence) {
      return;
    }
    if (!demoReady) {
      toast(demoDownloading ? '示范音频下载中，请稍候' : '示范音频下载失败，请重试');
      return;
    }
    if (currentSentence.startMs === null || currentSentence.endMs === null) {
      toast('示范音频准备中');
      return;
    }
    playRange(currentSentence.startMs, currentSentence.endMs);
  };

  const switchSentence = (seq: number) => {
    if (recording || preparing || evaluating || !results[seq]) {
      return;
    }
    stopDemo();
    setCurrent(seq);
  };

  const finish = async () => {
    if (!lesson || saving || preparing || recording || evaluating) {
      return;
    }
    if (practicedCount === 0) {
      toast('先完成一句再结束练习');
      return;
    }
    const sentences = lesson.sentences
      .filter((sentence) => results[sentence.seq])
      .sort((left, right) => left.seq - right.seq)
      .map((sentence) => {
        const result = results[sentence.seq];
        return {
          seq: sentence.seq,
          text: sentence.text,
          score: result.score,
          errorWords: result.errorWords,
        };
      });
    setSaving(true);
    try {
      const record = await recordsApi.create({
        lessonId: lesson.id,
        textbookName: lesson.textbookName,
        unitName: lesson.unitName,
        lessonTitle: lesson.title,
        totalCount: lesson.sentenceCount || lesson.sentences.length,
        sentences,
      });
      setResultRecord(record);
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const attemptCount = currentResult?.attempts ?? 0;
  const displayEvaluation = lastAttempts[currentSeq];
  const displayScore = displayEvaluation?.score ?? currentResult?.score;
  const displayErrorWords = displayEvaluation?.errorWords ?? currentResult?.errorWords ?? [];
  const issueCounts = countIssues(displayErrorWords);
  const extraText = extraCountText(displayEvaluation?.extraCount ?? 0);
  const remainingSeconds = Math.max(0, Math.ceil((MAX_RECORDING_MS - elapsedMs) / 1000));

  if (loading) {
    return <LoadingScreen text="正在加载课文…" />;
  }

  if (error || !lesson) {
    return (
      <Page header={<NavBar title="跟读练习" onBack={() => router.back()} />}>
        <ErrorState message={error || '课文加载失败'} onRetry={load} />
      </Page>
    );
  }

  if (!lesson.audioReady) {
    return (
      <Page
        header={
          <NavBar
            title={lesson.title}
            subtitle={`${lesson.textbookName} · ${lesson.unitName}`}
            onBack={() => router.back()}
          />
        }
      >
        <EmptyState
          title="示范音频准备中"
          description="老师正在准备这篇课文的示范音频，稍后再来。"
          actionLabel="重新加载"
          onAction={load}
          icon="wave"
        />
      </Page>
    );
  }

  return (
    <>
      <Page
        header={
          <NavBar
            title={lesson.title}
            subtitle={`第 ${currentSeq} 句 / 共 ${total} 句`}
            onBack={() => router.back()}
          />
        }
        footer={
          <View style={styles.footer}>
            <Text style={styles.footerHint}>点『结束练习』才会保存成绩</Text>
            <View testID="practice-end" collapsable={false}>
              <PrimaryButton
                title="结束练习"
                onPress={() => {
                  void finish();
                }}
                loading={saving}
                disabled={preparing || recording || evaluating}
                block
              />
            </View>
          </View>
        }
      >
        <Card padding={18} style={styles.currentCard}>
          <View style={styles.currentHead}>
            <Text style={styles.caption}>
              {currentResult ? `第 ${currentSeq} 句 · 本遍得分` : '先听一遍，再跟读'}
            </Text>
            <StatusTag tone={currentResult ? 'success' : 'neutral'}>
              {currentResult ? '已保存最好成绩' : '满 20 秒自动停止'}
            </StatusTag>
          </View>

          {displayScore !== undefined ? (
            <View style={styles.scoreLine}>
              <Text testID="practice-score" style={styles.scoreValue}>
                {displayScore}
              </Text>
              <Text style={styles.scoreUnit}>分</Text>
            </View>
          ) : null}

          <WordHighlight
            text={currentSentence?.text ?? ''}
            errorWords={displayErrorWords}
            style={styles.sentenceText}
          />

          <Pressable onPress={playDemo} style={styles.demoRow} accessibilityRole="button">
            <View style={styles.demoIcon}>
              <Icon name="play" color={tokens.colors.accent} size={18} />
            </View>
            <Text style={styles.demoText}>{demoPlaying ? '重新播放' : '播放示范'}</Text>
          </Pressable>

          {demoDownloading ? (
            <View style={styles.downloadBlock}>
              <Text style={styles.downloadText}>示范音频下载中 {downloadPercent}%</Text>
              <View style={styles.downloadTrack}>
                <View style={[styles.downloadFill, { width: `${downloadPercent}%` }]} />
              </View>
            </View>
          ) : null}

          {demoError ? (
            <View style={styles.downloadErrorRow}>
              <Text style={styles.downloadErrorText}>{demoError}</Text>
              <SecondaryButton title="重试" compact onPress={retryDemo} />
            </View>
          ) : null}

          {attemptCount > 0 || currentResult ? (
            <View style={styles.tagRow}>
              {attemptCount > 0 ? <StatusTag>本句已读 {attemptCount} 遍</StatusTag> : null}
              {currentResult ? <StatusTag>最高 {currentResult.score} 分</StatusTag> : null}
            </View>
          ) : null}

          {displayScore !== undefined ? (
            <View style={styles.issueRow}>
              <StatusTag tone={issueCounts.misread > 0 ? 'danger' : 'neutral'}>
                读错 {issueCounts.misread}
              </StatusTag>
              <StatusTag tone="neutral">漏读 {issueCounts.missing}</StatusTag>
              {extraText ? <StatusTag tone="neutral">{extraText}</StatusTag> : null}
            </View>
          ) : null}

          {displayErrorWords.map((issue, index) => (
            <Text
              key={`${issue.type}-${issue.word}-${index}`}
              style={[styles.tip, issue.type === 'MISREAD' && styles.tipDanger]}
            >
              {issueTip(issue)}
            </Text>
          ))}

          {recording ? (
            <View style={styles.recordArea}>
              <View style={styles.recordingLine}>
                <View style={styles.recordingDot} />
                <Text style={styles.recordingText}>正在录音</Text>
                <Text style={styles.countdown}>{remainingSeconds} 秒</Text>
              </View>
              <View testID="practice-stop" collapsable={false}>
                <PrimaryButton
                  title="停止并评分"
                  onPress={() => {
                    void stopAndEvaluate();
                  }}
                  block
                />
              </View>
            </View>
          ) : preparing || evaluating ? (
            <View style={styles.evaluatingLine}>
              <ActivityIndicator color={tokens.colors.accent} />
              <Text style={styles.evaluatingText}>
                {preparing ? '正在准备…' : '正在评分…'}
              </Text>
            </View>
          ) : currentResult ? (
            <View style={styles.actionRow}>
              <View style={styles.actionItem} testID="practice-record" collapsable={false}>
                <SecondaryButton
                  title={`重读（${attemptCount}/${MAX_ATTEMPTS} 遍）`}
                  onPress={() => {
                    void startRecording();
                  }}
                  block
                />
              </View>
              <View style={styles.actionItem} testID="practice-next" collapsable={false}>
                <PrimaryButton title="下一句" onPress={advance} disabled={!canAdvance} block />
              </View>
            </View>
          ) : (
            <View testID="practice-record" collapsable={false}>
              <PrimaryButton
                title="跟读这一句"
                onPress={() => {
                  void startRecording();
                }}
                block
              />
            </View>
          )}
        </Card>

        <SectionHeader
          title="本课句子"
          rightNode={
            <Text style={styles.practicedCount}>
              已练 {practicedCount}/{total}
            </Text>
          }
        />
        <Card padding={4}>
          {lesson.sentences.map((sentence) => {
            const result = results[sentence.seq];
            const selectable = Boolean(result) && !preparing && !recording && !evaluating;
            return (
              <SentenceRow
                key={sentence.id}
                seq={sentence.seq}
                text={sentence.text}
                score={result?.score}
                errorWords={result?.errorWords}
                active={sentence.seq === currentSeq}
                disabled={!selectable}
                onPress={selectable ? () => switchSentence(sentence.seq) : undefined}
              />
            );
          })}
        </Card>
      </Page>

      <Modal
        visible={resultRecord !== null}
        transparent
        animationType="fade"
        onRequestClose={() => router.back()}
      >
        <View style={styles.mask}>
          <View style={styles.dialog}>
            <Text style={styles.dialogTitle}>练习完成</Text>
            <Text style={styles.dialogScore}>
              {resultRecord?.totalScore ?? 0}
              <Text style={styles.dialogScoreUnit}> 分</Text>
            </Text>
            <Text style={styles.dialogMessage}>
              已练 {resultRecord?.practicedCount ?? 0}/{resultRecord?.totalCount ?? 0} 句 ·
              本次练习记录已保存
            </Text>
            <View style={styles.dialogButtons}>
              <Pressable
                style={[styles.dialogButton, styles.dialogGhost]}
                onPress={() => {
                  if (resultRecord) {
                    router.replace(`/records/detail/${resultRecord.id}`);
                  }
                }}
              >
                <Text style={styles.dialogGhostText}>查看记录</Text>
              </Pressable>
              <Pressable
                style={[styles.dialogButton, styles.dialogPrimary]}
                onPress={() => router.back()}
              >
                <Text style={styles.dialogPrimaryText}>完成</Text>
              </Pressable>
            </View>
          </View>
        </View>
      </Modal>
    </>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    currentCard: { gap: 12 },
    currentHead: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 10,
    },
    caption: { flex: 1, fontSize: 12, color: tokens.colors.fg3 },
    scoreLine: { flexDirection: 'row', alignItems: 'baseline', gap: 4 },
    scoreValue: {
      fontSize: 44,
      lineHeight: 50,
      fontWeight: '700',
      color: tokens.colors.fg,
      fontVariant: ['tabular-nums'],
    },
    scoreUnit: { fontSize: 13, color: tokens.colors.fg3 },
    sentenceText: {
      fontSize: 25,
      lineHeight: 38,
      fontWeight: '600',
      color: tokens.colors.fg,
      letterSpacing: 0.2,
    },
    demoRow: {
      minHeight: 46,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 12,
      borderRadius: tokens.radius.item,
      backgroundColor: tokens.colors.surface2,
    },
    demoIcon: {
      width: 28,
      height: 28,
      borderRadius: 14,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface,
    },
    demoText: { fontSize: 13, fontWeight: '600', color: tokens.colors.fg2 },
    downloadBlock: { gap: 4 },
    downloadText: { fontSize: 11, color: tokens.colors.fg3 },
    downloadTrack: {
      height: 4,
      borderRadius: 2,
      backgroundColor: tokens.colors.surface3,
      overflow: 'hidden',
    },
    downloadFill: { height: 4, borderRadius: 2, backgroundColor: tokens.colors.accent },
    downloadErrorRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    downloadErrorText: { flex: 1, fontSize: 11, lineHeight: 17, color: tokens.colors.danger },
    tagRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
    issueRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
    tip: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg2 },
    tipDanger: { color: tokens.colors.danger },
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
    recordingDot: {
      width: 8,
      height: 8,
      borderRadius: 4,
      backgroundColor: tokens.colors.danger,
    },
    recordingText: { flex: 1, fontSize: 13, fontWeight: '600', color: tokens.colors.danger },
    countdown: {
      fontSize: 15,
      fontWeight: '700',
      color: tokens.colors.danger,
      fontVariant: ['tabular-nums'],
    },
    evaluatingLine: {
      minHeight: 44,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 10,
    },
    evaluatingText: { fontSize: 13, color: tokens.colors.fg2 },
    actionRow: { flexDirection: 'row', gap: 10 },
    actionItem: { flex: 1 },
    practicedCount: { fontSize: 12, color: tokens.colors.fg3 },
    footer: {
      gap: 8,
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
    footerHint: { textAlign: 'center', fontSize: 11, color: tokens.colors.fg3 },
    mask: {
      flex: 1,
      backgroundColor: tokens.colors.scrim,
      alignItems: 'center',
      justifyContent: 'center',
      paddingHorizontal: 34,
    },
    dialog: {
      width: '100%',
      maxWidth: 316,
      backgroundColor: tokens.colors.surface2,
      borderRadius: tokens.radius.dialog,
      paddingHorizontal: 20,
      paddingTop: 24,
      paddingBottom: 18,
    },
    dialogTitle: {
      fontSize: 16.5,
      fontWeight: '600',
      color: tokens.colors.fg,
      textAlign: 'center',
    },
    dialogScore: {
      marginTop: 10,
      fontSize: 40,
      lineHeight: 48,
      fontWeight: '700',
      color: tokens.colors.fg,
      textAlign: 'center',
      fontVariant: ['tabular-nums'],
    },
    dialogScoreUnit: { fontSize: 14, fontWeight: '400', color: tokens.colors.fg3 },
    dialogMessage: {
      marginTop: 8,
      fontSize: 12.5,
      lineHeight: 21,
      color: tokens.colors.fg2,
      textAlign: 'center',
    },
    dialogButtons: { marginTop: 18, flexDirection: 'row', gap: 9 },
    dialogButton: {
      flex: 1,
      minHeight: 42,
      borderRadius: tokens.radius.pill,
      alignItems: 'center',
      justifyContent: 'center',
    },
    dialogGhost: {
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
    },
    dialogPrimary: { backgroundColor: tokens.colors.accent },
    dialogGhostText: { fontSize: 13.5, fontWeight: '600', color: tokens.colors.fg2 },
    dialogPrimaryText: { fontSize: 13.5, fontWeight: '600', color: tokens.colors.onAccent },
  });
}
