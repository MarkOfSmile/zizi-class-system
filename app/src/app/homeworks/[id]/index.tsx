/**
 * 跟读页：整页课本、点块操作栏、跟读/朗读/背诵、自动提交与完整报告入口。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { assignmentsApi } from '../../../api/assignments';
import { errorMessage } from '../../../api/client';
import { recordsApi } from '../../../api/records';
import {
  parseReadingResult,
  speechAttemptErrorMessage,
  SPEECH_NO_SPEECH_MESSAGE,
  SPEECH_UNSUPPORTED_MESSAGE,
} from '../../../api/speech';
import type {
  AssignmentDetail,
  AssignmentSection,
  AssignmentSentence,
  SpeechReport,
  WordIssue,
} from '../../../api/types';
import {
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
} from '../../../components/base';
import {
  PracticePanel,
  type FollowSentenceResult,
  type PracticeMode,
} from '../../../components/homework/PracticePanel';
import { PageViewer } from '../../../components/textbook/PageViewer';
import {
  isRecordingTooShort,
  waitForSpeechStart,
} from '../../../hooks/usePracticeSession';
import { useDemoAudio } from '../../../media';
import {
  buildMockResult,
  getSpeechCredential,
  isSpeechSupported,
  useSpeechSession,
} from '../../../media/speech';
import type { SpeechRawResult } from '../../../media/speech';
import { setPracticeReport } from '../../../media/speech/practiceReports';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import {
  aggregatePracticeReport,
  autoSubmitDelayMs,
  buildSectionReferenceText,
  buildSentenceReferenceText,
  countdownText,
  sentenceAutoSubmitDelayMs,
} from '../../../utils/assignmentSpeech';

interface FollowEntry extends FollowSentenceResult {
  report?: SpeechReport | null;
}

interface RecordingTarget {
  kind: 'section' | 'sentence';
  text: string;
  seq: number;
  sectionId: string;
  mode: PracticeMode;
}

function normalizeMode(value: unknown): PracticeMode {
  return value === 'read' || value === 'recite' || value === 'follow' ? value : 'follow';
}

export default function AssignmentPracticeScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; mode?: string; sectionId?: string }>();
  const assignmentId = typeof params.id === 'string' ? params.id : '';
  const initialSectionId = typeof params.sectionId === 'string' ? params.sectionId : '';

  const [detail, setDetail] = useState<AssignmentDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [currentPageNo, setCurrentPageNo] = useState(0);
  const [selectedId, setSelectedId] = useState(initialSectionId);
  const [sheetVisible, setSheetVisible] = useState(Boolean(initialSectionId));
  const [mode, setMode] = useState<PracticeMode>(normalizeMode(params.mode));
  const [autoSubmit, setAutoSubmit] = useState(false);
  const [preparing, setPreparing] = useState(false);
  const [recording, setRecording] = useState(false);
  const [evaluating, setEvaluating] = useState(false);
  const [elapsedMs, setElapsedMs] = useState(0);
  const [lastScore, setLastScore] = useState<number | null>(null);
  const [lastStatus, setLastStatus] = useState<string | null>(null);
  const [lastRecordingId, setLastRecordingId] = useState<string | null>(null);
  const [followResults, setFollowResults] = useState<Record<number, FollowEntry>>({});
  const [currentSeq, setCurrentSeq] = useState(1);
  const [revealText, setRevealText] = useState(false);
  /** 操作栏内提示：错误提示必须显示在弹层内部，全局 Toast 会被 Modal 盖住。 */
  const [panelNotice, setPanelNotice] = useState<string | null>(null);

  const { start: startSpeech, stop: stopSpeech, cancel: cancelSpeech } = useSpeechSession();
  const mountedRef = useRef(true);
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const autoStopRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const startedAtRef = useRef(0);
  const targetRef = useRef<RecordingTarget | null>(null);
  const stoppingRef = useRef(false);
  const localMockRef = useRef(false);
  const autoSubmitRef = useRef(false);
  const modeRef = useRef<PracticeMode>(mode);
  const stopRef = useRef<() => Promise<void>>(async () => undefined);

  const pages = useMemo(() => {
    if (!detail) {
      return [];
    }
    const fromLessons = detail.lessons.flatMap((lesson) => lesson.pages);
    if (fromLessons.length > 0) {
      return [...fromLessons].sort((left, right) => left.pageNo - right.pageNo);
    }
    const grouped = new Map<number, AssignmentSection[]>();
    detail.sections.forEach((section) => {
      const list = grouped.get(section.pageNo) ?? [];
      list.push(section);
      grouped.set(section.pageNo, list);
    });
    return [...grouped.entries()]
      .sort(([left], [right]) => left - right)
      .map(([pageNo, sections]) => ({
        pageNo,
        pageImageUrl: sections[0]?.pageImageUrl ?? null,
        pageImageWidth: sections[0]?.pageImageWidth ?? null,
        pageImageHeight: sections[0]?.pageImageHeight ?? null,
        sections,
      }));
  }, [detail]);

  const sections = useMemo(
    () => pages.flatMap((page) => page.sections).sort((left, right) => left.sort - right.sort),
    [pages],
  );
  const selected = sections.find(
    (section) => section.id === selectedId || String(section.sourceSectionId) === selectedId,
  ) ?? null;
  const currentSentence: AssignmentSentence | null =
    selected?.sentences.find((sentence) => sentence.seq === currentSeq)
    ?? selected?.sentences[0]
    ?? null;
  const followSupported = Boolean(selected && selected.sentences.length > 0 && selected.hasAudio);

  const audioSource = selected?.audioUrl
    ? {
      audioVersion: selected.id,
      loadLink: async () => ({ url: selected.audioUrl as string }),
    }
    : null;
  const demo = useDemoAudio(audioSource);

  const autoDelay = useMemo(() => {
    if (!selected) {
      return null;
    }
    return mode === 'follow'
      ? sentenceAutoSubmitDelayMs(currentSentence?.startMs, currentSentence?.endMs)
      : autoSubmitDelayMs(selected.audioDurationMs);
  }, [currentSentence?.endMs, currentSentence?.startMs, mode, selected]);

  useEffect(() => {
    autoSubmitRef.current = autoSubmit;
  }, [autoSubmit]);
  useEffect(() => {
    modeRef.current = mode;
  }, [mode]);

  const clearTimers = useCallback(() => {
    if (timerRef.current !== null) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
    if (autoStopRef.current !== null) {
      clearTimeout(autoStopRef.current);
      autoStopRef.current = null;
    }
  }, []);

  const notify = useCallback((message: string) => {
    setPanelNotice(message);
    toast(message);
  }, [toast]);

  const discardRecording = useCallback(() => {
    clearTimers();
    targetRef.current = null;
    localMockRef.current = false;
    stoppingRef.current = false;
    if (mountedRef.current) {
      setRecording(false);
      setPreparing(false);
      setEvaluating(false);
      setElapsedMs(0);
    }
    void cancelSpeech();
  }, [cancelSpeech, clearTimers]);

  useEffect(() => () => {
    mountedRef.current = false;
    clearTimers();
    void cancelSpeech();
  }, [cancelSpeech, clearTimers]);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await assignmentsApi.detail(assignmentId);
      if (!mountedRef.current) {
        return;
      }
      setDetail(result);
      const allSections = result.lessons.flatMap((lesson) => lesson.pages.flatMap((page) => page.sections));
      const initial = allSections.find(
        (section) => section.id === initialSectionId || String(section.sourceSectionId) === initialSectionId,
      );
      if (initial) {
        setSelectedId(initial.id ?? String(initial.sourceSectionId));
        setCurrentPageNo(initial.pageNo);
      } else if (allSections.length > 0) {
        setCurrentPageNo(allSections[0].pageNo);
      }
      if (initial) {
        setSheetVisible(true);
      }
    } catch (err) {
      if (mountedRef.current) {
        setError(errorMessage(err));
      }
    } finally {
      if (mountedRef.current) {
        setLoading(false);
      }
    }
  }, [assignmentId, initialSectionId]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (!selected) {
      return;
    }
    setCurrentSeq(selected.sentences[0]?.seq ?? 1);
    setRevealText(false);
    setLastScore(null);
    setLastStatus(null);
    setLastRecordingId(null);
    setPanelNotice(null);
  }, [selected?.id]);

  const playDemo = useCallback(() => {
    if (!selected || !selected.hasAudio) {
      return;
    }
    if (mode === 'follow' && currentSentence?.startMs != null && currentSentence.endMs != null) {
      demo.playRange(currentSentence.startMs, currentSentence.endMs);
      return;
    }
    demo.playRange(0, selected.audioDurationMs ?? 0);
  }, [currentSentence, demo, mode, selected]);

  const startRecording = useCallback(async () => {
    if (!selected || recording || preparing || evaluating) {
      return;
    }
    if (!isSpeechSupported()) {
      notify(SPEECH_UNSUPPORTED_MESSAGE);
      return;
    }
    if (mode === 'follow' && !followSupported) {
      notify('本段暂不支持逐句跟读');
      return;
    }
    const target: RecordingTarget = mode === 'follow'
      ? {
        kind: 'sentence',
        text: currentSentence ? buildSentenceReferenceText(currentSentence) : '',
        seq: currentSentence?.seq ?? 1,
        sectionId: selected.id ?? String(selected.sourceSectionId),
        mode,
      }
      : {
        kind: 'section',
        text: buildSectionReferenceText(selected),
        seq: 0,
        sectionId: selected.id ?? String(selected.sourceSectionId),
        mode,
      };
    if (!target.text) {
      notify(mode === 'follow' ? '本句暂无可跟读的文字' : '本段暂无可朗读的文字');
      return;
    }
    targetRef.current = target;
    setPanelNotice(null);
    setPreparing(true);
    setLastScore(null);
    setLastStatus(null);
    try {
      const credential = await getSpeechCredential();
      localMockRef.current = credential.mode === 'mock';
      if (!localMockRef.current) {
        const started = await waitForSpeechStart(startSpeech({
          referenceText: target.text,
          credential,
          purpose: 'homework',
        }));
        if (!started) {
          throw new Error('评测启动超时，请重试');
        }
      }
      if (!mountedRef.current || targetRef.current !== target) {
        discardRecording();
        return;
      }
      stoppingRef.current = false;
      startedAtRef.current = Date.now();
      setPreparing(false);
      setRecording(true);
      setElapsedMs(0);
      timerRef.current = setInterval(() => {
        if (mountedRef.current) {
          setElapsedMs(Date.now() - startedAtRef.current);
        }
      }, 200);
      const delay = target.kind === 'sentence'
        ? sentenceAutoSubmitDelayMs(currentSentence?.startMs, currentSentence?.endMs)
        : autoSubmitDelayMs(selected.audioDurationMs);
      if (autoSubmitRef.current && delay) {
        autoStopRef.current = setTimeout(() => {
          void stopRef.current();
        }, delay);
      }
    } catch (err) {
      setPreparing(false);
      const message = speechAttemptErrorMessage(err);
      if (message) {
        notify(message);
      }
      void cancelSpeech();
      targetRef.current = null;
    }
  }, [
    cancelSpeech,
    currentSentence,
    discardRecording,
    evaluating,
    followSupported,
    mode,
    notify,
    preparing,
    recording,
    selected,
    startSpeech,
  ]);

  const stopAndSubmit = useCallback(async () => {
    if (stoppingRef.current) {
      return;
    }
    const target = targetRef.current;
    if (!target || !selected) {
      return;
    }
    stoppingRef.current = true;
    const duration = Date.now() - startedAtRef.current;
    clearTimers();
    setRecording(false);
    setPreparing(false);
    setPanelNotice(null);
    if (isRecordingTooShort(duration)) {
      setEvaluating(false);
      setElapsedMs(0);
      targetRef.current = null;
      stoppingRef.current = false;
      notify(SPEECH_NO_SPEECH_MESSAGE);
      void cancelSpeech();
      return;
    }
    setEvaluating(true);
    try {
      let raw: SpeechRawResult;
      if (localMockRef.current) {
        raw = buildMockResult(target.text, duration, 'homework');
      } else {
        raw = await stopSpeech();
      }
      if (target.kind === 'sentence') {
        const parsed = await parseReadingResult(target.text, raw);
        if (!mountedRef.current) {
          return;
        }
        setFollowResults((current) => ({
          ...current,
          [target.seq]: { score: parsed.score, errorWords: parsed.errorWords, report: parsed.report ?? null },
        }));
        setLastScore(parsed.score);
        setLastStatus(parsed.score >= 60 ? 'passed' : 'pending');
        setLastRecordingId(null);
        const next = selected.sentences.find((sentence) => sentence.seq > target.seq);
        if (next) {
          setCurrentSeq(next.seq);
        }
      } else {
        const result = await assignmentsApi.submitRecording(assignmentId, target.sectionId, {
          mode: target.mode === 'recite' ? 2 : 1,
          result: raw,
        });
        if (!mountedRef.current) {
          return;
        }
        setLastScore(result.recording.currentScore);
        setLastStatus(result.recording.passed ? 'passed' : 'pending');
        setLastRecordingId(result.recording.id);
        if (target.mode === 'recite' && result.recording.passed) {
          setRevealText(true);
        }
        setDetail((current) => current ? {
          ...current,
          sections: current.sections.map((section) => (
            section.id === target.sectionId
              ? {
                ...section,
                myReadValidCount: result.readValidCount,
                myReadCompleted: result.readCompleted,
                myRecitePassed: result.recitePassed,
              }
              : section
          )),
          lessons: current.lessons.map((lesson) => ({
            ...lesson,
            pages: lesson.pages.map((page) => ({
              ...page,
              sections: page.sections.map((section) => (
                section.id === target.sectionId
                  ? {
                    ...section,
                    myReadValidCount: result.readValidCount,
                    myReadCompleted: result.readCompleted,
                    myRecitePassed: result.recitePassed,
                  }
                  : section
              )),
            })),
          })),
        } : current);
      }
    } catch (err) {
      const message = speechAttemptErrorMessage(err);
      notify(message ?? errorMessage(err));
    } finally {
      if (mountedRef.current) {
        setEvaluating(false);
        setElapsedMs(0);
      }
      targetRef.current = null;
      stoppingRef.current = false;
      localMockRef.current = false;
    }
  }, [assignmentId, cancelSpeech, clearTimers, notify, selected, stopSpeech]);

  stopRef.current = stopAndSubmit;

  const viewReport = useCallback(() => {
    if (!selected) {
      return;
    }
    const sectionId = selected.id ?? String(selected.sourceSectionId);
    if (mode === 'follow') {
      const report = aggregatePracticeReport(
        Object.values(followResults)
          .map((entry) => entry.report)
          .filter((item): item is SpeechReport => item != null),
      );
      if (!report) {
        notify('先完成一句跟读再查看报告');
        return;
      }
      setPracticeReport(assignmentId, sectionId, report);
      router.push({
        pathname: '/homeworks/[id]/report',
        params: { id: assignmentId, sectionId, practice: '1' },
      });
      return;
    }
    if (!lastRecordingId) {
      notify('还没有可查看的报告');
      return;
    }
    router.push({
      pathname: '/homeworks/[id]/report',
      params: {
        id: assignmentId,
        sectionId,
        recordingId: lastRecordingId,
        mode: mode === 'recite' ? 'recite' : 'read',
      },
    });
  }, [assignmentId, followResults, lastRecordingId, mode, notify, router, selected]);

  const endPractice = useCallback(async () => {
    if (!selected) {
      return;
    }
    const scored = selected.sentences
      .map((sentence) => ({ sentence, result: followResults[sentence.seq] }))
      .filter((item) => item.result != null);
    if (scored.length === 0) {
      notify('先完成一句跟读再结束练习');
      return;
    }
    try {
      await recordsApi.create({
        lessonId: selected.sourceLessonId,
        textbookName: selected.textbookName,
        unitName: selected.unitName,
        lessonTitle: selected.lessonTitle,
        totalCount: selected.sentences.length,
        sentences: scored.map((item) => ({
          seq: item.sentence.seq,
          text: item.sentence.text,
          score: item.result?.score ?? 0,
          errorWords: item.result?.errorWords ?? [],
        })),
      });
      toast('练习记录已保存');
      router.back();
    } catch (err) {
      notify(errorMessage(err));
    }
  }, [followResults, notify, router, selected, toast]);

  if (loading) {
    return <LoadingScreen text="正在打开作业…" />;
  }
  if (error || !detail) {
    return (
      <Page header={<NavBar title="跟读页" onBack={() => router.back()} />}>
        <ErrorState message={error || '作业加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const reciteMasked = mode === 'recite'
    && !revealText
    && !(selected?.reciteEnabled ? selected.myRecitePassed === true : lastStatus === 'passed');

  return (
    <Page
      scroll={false}
      header={
        <NavBar
          title={selected ? `${selected.sectionCode} ${selected.sectionTitle}` : '跟读页'}
          subtitle={selected
            ? `第 ${selected.pageNo} 页 · 跟读页`
            : `${detail.lessons[0]?.unitName ?? ''} ${detail.lessons[0]?.lessonTitle ?? ''}`.trim()}
          onBack={() => router.back()}
          rightText={mode === 'follow' || lastRecordingId ? '分数报告' : undefined}
          onRight={mode === 'follow' || lastRecordingId ? () => viewReport() : undefined}
        />
      }
    >
      <PageViewer
        pages={pages}
        currentPageNo={currentPageNo}
        onPageChange={setCurrentPageNo}
        selectedSectionId={selectedId}
        onSelectSection={(section) => {
          if (recording || preparing || evaluating) {
            notify('先停止当前录音');
            return;
          }
          setSelectedId(section.id ?? String(section.sourceSectionId));
          setMode(normalizeMode(params.mode));
          setPanelNotice(null);
          setSheetVisible(true);
        }}
        mode={mode}
        reciteMaskSectionId={reciteMasked && selected ? selected.id : null}
        bottomOverlay={
          <Pressable onPress={() => {
            if (!selected?.id) {
              return;
            }
            setPanelNotice(null);
            setSheetVisible(true);
          }}>
            <View style={styles.hintBar}>
              <Text style={styles.hintText}>
                {selected ? `${selected.sectionCode} 块 · 点此处打开操作栏` : '点课本上的 A/B/C/D 块开始'}
              </Text>
            </View>
          </Pressable>
        }
      />
      <PracticePanel
        visible={sheetVisible && selected != null}
        onClose={() => {
          if (!recording && !preparing && !evaluating) {
            setSheetVisible(false);
          }
        }}
        section={selected}
        mode={mode}
        onModeChange={(next) => {
          if (next === 'follow' && !followSupported) {
            notify('本段暂不支持逐句跟读');
            return;
          }
          if (next !== 'follow' && !selected?.text) {
            notify('本段暂无可朗读的文字');
            return;
          }
          setMode(next);
          setRevealText(false);
          setLastScore(null);
          setLastStatus(null);
          setLastRecordingId(null);
          setPanelNotice(null);
        }}
        followSupported={followSupported}
        readScoreLine={detail.readScoreLine}
        reciteScoreLine={detail.reciteScoreLine}
        readValidCount={detail.readValidCount}
        readValid={selected?.myReadValidCount ?? 0}
        readCompleted={selected?.myReadCompleted === true}
        recitePassed={selected?.myRecitePassed === true}
        readEnabled={selected?.readEnabled === true}
        reciteEnabled={selected?.reciteEnabled === true}
        autoSubmit={autoSubmit}
        onAutoSubmitChange={setAutoSubmit}
        autoDelayMs={autoDelay}
        recording={recording}
        preparing={preparing}
        evaluating={evaluating}
        elapsedMs={elapsedMs}
        hasAudio={selected?.hasAudio === true}
        audioReady={demo.ready}
        audioError={demo.error}
        playing={demo.playing}
        onPlayDemo={playDemo}
        onStart={() => void startRecording()}
        onStop={() => void stopAndSubmit()}
        lastScore={lastScore}
        lastStatus={lastStatus}
        onViewReport={viewReport}
        followSentences={selected?.sentences ?? []}
        currentSeq={currentSeq}
        followResults={followResults}
        onSelectSeq={setCurrentSeq}
        onEndPractice={() => void endPractice()}
        supported={isSpeechSupported()}
        revealText={revealText}
        onToggleReveal={() => setRevealText((current) => !current)}
        notice={panelNotice}
      />
      {recording ? (
        <View style={styles.recordingBanner}>
          <Text style={styles.recordingText}>
            {autoSubmit && autoDelay ? `录音中 · ${countdownText((autoDelay - elapsedMs) / 1000)}` : '录音中'}
          </Text>
          <Pressable onPress={() => void stopAndSubmit()} hitSlop={8}>
            <Text style={styles.recordingAction}>停止并提交</Text>
          </Pressable>
        </View>
      ) : null}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    hintBar: {
      marginHorizontal: tokens.spacing.page,
      marginBottom: 4,
      paddingVertical: 10,
      paddingHorizontal: 14,
      borderRadius: tokens.radius.pill,
      backgroundColor: tokens.colors.surface,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.line,
      alignItems: 'center',
    },
    hintText: { fontSize: 12, color: tokens.colors.fg3 },
    recordingBanner: {
      position: 'absolute',
      left: tokens.spacing.page,
      right: tokens.spacing.page,
      bottom: 18,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderRadius: tokens.radius.item,
      backgroundColor: tokens.colors.fg,
    },
    recordingText: { fontSize: 12.5, fontWeight: '600', color: tokens.colors.bg },
    recordingAction: { fontSize: 12.5, fontWeight: '700', color: tokens.colors.accent },
  });
}
