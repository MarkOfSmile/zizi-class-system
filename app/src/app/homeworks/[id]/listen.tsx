/**
 * 听力任务：整篇播放/暂停、进度上报与完成标记；不提供可拖动进度条。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AppState, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { studentHomeworksApi } from '../../../api/studentHomeworks';
import type { HomeworkDetail, ListenLessonState } from '../../../api/types';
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
} from '../../../components/base';
import { useHomeworkAudio, type HomeworkAudioSource } from '../../../media';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';

const REPORT_INTERVAL_MS = 15_000;

function formatSeconds(ms: number): string {
  return `${Math.floor(Math.max(0, ms) / 1000)} 秒`;
}

export default function ListenTaskScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const homeworkId = typeof params.id === 'string' ? params.id : '';
  const [detail, setDetail] = useState<HomeworkDetail | null>(null);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [lessonStates, setLessonStates] = useState<Record<string, ListenLessonState>>({});
  const [taskCompleted, setTaskCompleted] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await studentHomeworksApi.detail(homeworkId);
      setDetail(result);
      const states: Record<string, ListenLessonState> = {};
      result.listen.lessons.forEach((lesson) => {
        states[lesson.lessonSnapshotId] = lesson;
      });
      setLessonStates(states);
      setTaskCompleted(result.listen.status === 2);
      const first = result.listen.lessons[0];
      if (first) {
        setSelectedId((current) => current ?? first.lessonSnapshotId);
      }
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [homeworkId]);

  useEffect(() => {
    void load();
  }, [load]);

  const audioLessons = useMemo(
    () => detail?.lessons.filter((lesson) => lesson.audioReady) ?? [],
    [detail?.lessons],
  );
  const selectedLesson = audioLessons.find((lesson) => lesson.id === selectedId) ?? null;
  const source = useMemo<HomeworkAudioSource | null>(() => {
    if (!homeworkId || !selectedLesson) {
      return null;
    }
    const snapshotId = selectedLesson.id;
    return {
      audioVersion: selectedLesson.audioVersion || `snapshot-${snapshotId}`,
      loadLink: async () => {
        const link = await studentHomeworksApi.fetchAudio(homeworkId, snapshotId);
        return {
          url: link.url,
          size: link.size,
          contentType: link.contentType,
          fileName: link.fileName,
        };
      },
    };
  }, [homeworkId, selectedLesson]);
  const audio = useHomeworkAudio(source);
  const positionRef = useRef(0);
  const selectedRef = useRef<string | null>(null);

  useEffect(() => {
    positionRef.current = audio.positionMs;
  }, [audio.positionMs]);

  useEffect(() => {
    selectedRef.current = selectedId;
  }, [selectedId]);

  const report = useCallback(async (positionMs: number, lessonId?: string | null) => {
    const target = lessonId ?? selectedRef.current;
    if (!homeworkId || !target) {
      return;
    }
    try {
      const result = await studentHomeworksApi.listenProgress(homeworkId, target, Math.round(positionMs));
      setLessonStates((current) => ({ ...current, [target]: result.lesson }));
      setTaskCompleted(result.task.status === 2);
    } catch (err) {
      toast(errorMessage(err));
    }
  }, [homeworkId, toast]);

  useEffect(() => {
    if (!audio.playing || !selectedId) {
      return;
    }
    const timer = setInterval(() => {
      if (positionRef.current <= 0) {
        return;
      }
      void report(positionRef.current, selectedId);
    }, REPORT_INTERVAL_MS);
    return () => clearInterval(timer);
  }, [audio.playing, report, selectedId]);

  const reportRef = useRef(report);
  useEffect(() => {
    reportRef.current = report;
  }, [report]);

  // 播放结束/暂停时补报一次，确保距结尾 1 秒内的完成状态能落库。
  const wasPlayingRef = useRef(false);
  useEffect(() => {
    if (wasPlayingRef.current && !audio.playing && positionRef.current > 0) {
      void report(positionRef.current, selectedRef.current);
    }
    wasPlayingRef.current = audio.playing;
  }, [audio.playing, report]);

  useEffect(() => () => {
    if (positionRef.current > 0) {
      void reportRef.current(positionRef.current, selectedRef.current);
    }
  }, []);

  // 切后台时补报一次，回到前台后按 15 秒间隔继续。
  useEffect(() => {
    const subscription = AppState.addEventListener('change', (state) => {
      if (state !== 'active' && positionRef.current > 0) {
        void reportRef.current(positionRef.current, selectedRef.current);
      }
    });
    return () => subscription.remove();
  }, []);

  useEffect(() => {
    if (audio.error) {
      toast(audio.error);
    }
  }, [audio.error, toast]);

  const selectLesson = (lessonId: string) => {
    if (audio.playing) {
      void report(audio.positionMs, selectedId);
      audio.pause();
    }
    setSelectedId(lessonId);
  };

  const togglePlay = () => {
    if (!selectedLesson) {
      return;
    }
    if (audio.playing) {
      // 暂停后的补报由 playing 状态变化统一处理，避免重复上报。
      audio.pause();
      return;
    }
    const state = lessonStates[selectedLesson.id];
    const startAt = state && !state.completed ? state.listenedMs : 0;
    audio.playFrom(startAt);
  };

  if (loading) {
    return <LoadingScreen text="正在加载听力任务…" />;
  }

  if (error || !detail) {
    return (
      <Page header={<NavBar title="听" onBack={() => router.back()} />}>
        <ErrorState message={error || '听力任务加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  if (audioLessons.length === 0) {
    return (
      <Page header={<NavBar title="听" onBack={() => router.back()} />}>
        <EmptyState title="本次作业没有听力任务" description="所选课文都没有音频。" icon="wave" />
      </Page>
    );
  }

  const selectedState = selectedLesson ? lessonStates[selectedLesson.id] : null;
  const durationMs = selectedLesson?.audioDurationMs ?? audio.durationMs;
  const displayPosition = selectedLesson?.id === selectedId ? audio.positionMs : 0;
  const percent = durationMs > 0 ? Math.min(100, (displayPosition / durationMs) * 100) : 0;

  return (
    <Page header={<NavBar title="听" subtitle={detail.title} onBack={() => router.back()} />}>
      <Card padding={16} style={styles.playerCard}>
        <View style={styles.playerHead}>
          <View style={styles.playerMain}>
            <Text style={styles.playerTitle} numberOfLines={2}>
              {selectedLesson?.title ?? '选择课文'}
            </Text>
            <Text style={styles.playerMeta}>
              {selectedState?.completed
                ? '已听完'
                : selectedState && selectedState.listenedMs > 0
                  ? `上次听到 ${formatSeconds(selectedState.listenedMs)}`
                  : '从头开始听'}
            </Text>
          </View>
          {taskCompleted ? <StatusTag tone="success">听任务已完成</StatusTag> : null}
        </View>

        <View style={styles.progressTrack}>
          <View style={[styles.progressFill, { width: `${percent}%` }]} />
        </View>
        <View style={styles.progressMeta}>
          <Text style={styles.progressText}>{formatSeconds(displayPosition)}</Text>
          <Text style={styles.progressText}>{durationMs > 0 ? formatSeconds(durationMs) : '—'}</Text>
        </View>

        {audio.downloading ? (
          <View style={styles.downloadRow}>
            <Text style={styles.downloadText}>音频下载中 {audio.downloadPercent}%</Text>
            <View style={styles.downloadTrack}>
              <View style={[styles.downloadFill, { width: `${audio.downloadPercent}%` }]} />
            </View>
          </View>
        ) : null}

        {audio.error ? (
          <View style={styles.errorRow}>
            <Text style={styles.errorText}>{audio.error}</Text>
            <SecondaryButton title="重试" compact onPress={audio.retry} />
          </View>
        ) : null}

        <PrimaryButton
          title={audio.downloading
            ? `下载中 ${audio.downloadPercent}%`
            : audio.playing
              ? '暂停'
              : selectedState?.completed
                ? '再听一遍'
                : '播放'}
          onPress={togglePlay}
          disabled={audio.downloading}
          block
        />
        <Text style={styles.hint}>播放过程中会自动保存进度，不能拖动进度条。</Text>
      </Card>

      <SectionHeader
        title="课文音频"
        rightNode={
          <Text style={styles.progressText}>
            已听完 {audioLessons.filter((lesson) => lessonStates[lesson.id]?.completed).length}/
            {audioLessons.length}
          </Text>
        }
      />
      <Card padding={2}>
        {audioLessons.map((lesson) => {
          const state = lessonStates[lesson.id];
          return (
            <Pressable
              key={lesson.id}
              onPress={() => selectLesson(lesson.id)}
              style={({ pressed }) => [
                styles.lessonRow,
                selectedId === lesson.id && styles.lessonRowActive,
                pressed && styles.pressed,
              ]}
            >
              <View style={styles.playIcon}>
                <Icon
                  name={selectedId === lesson.id && audio.playing ? 'activity' : 'play'}
                  color={tokens.colors.accent}
                  size={16}
                />
              </View>
              <View style={styles.lessonMain}>
                <Text style={styles.lessonTitle} numberOfLines={1}>
                  {lesson.title}
                </Text>
                <Text style={styles.lessonMeta}>
                  {state?.completed
                    ? '已听完'
                    : state && state.listenedMs > 0
                      ? `听到 ${formatSeconds(state.listenedMs)}`
                      : '未开始'}
                </Text>
              </View>
              <StatusTag tone={state?.completed ? 'success' : 'neutral'}>
                {state?.completed ? '完成' : '未完成'}
              </StatusTag>
            </Pressable>
          );
        })}
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    playerCard: { gap: 10 },
    playerHead: { flexDirection: 'row', alignItems: 'flex-start', gap: 10 },
    playerMain: { flex: 1, gap: 4 },
    playerTitle: { fontSize: 18, fontWeight: '600', color: tokens.colors.fg },
    playerMeta: { fontSize: 12, color: tokens.colors.fg3 },
    progressTrack: {
      height: 8,
      borderRadius: 4,
      backgroundColor: tokens.colors.surface3,
      overflow: 'hidden',
    },
    progressFill: { height: 8, borderRadius: 4, backgroundColor: tokens.colors.accent },
    progressMeta: { flexDirection: 'row', justifyContent: 'space-between' },
    progressText: { fontSize: 11, color: tokens.colors.fg3, fontVariant: ['tabular-nums'] },
    downloadRow: { gap: 4 },
    downloadText: { fontSize: 11, color: tokens.colors.fg3 },
    downloadTrack: {
      height: 4,
      borderRadius: 2,
      backgroundColor: tokens.colors.surface3,
      overflow: 'hidden',
    },
    downloadFill: { height: 4, borderRadius: 2, backgroundColor: tokens.colors.accent },
    errorRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    errorText: { flex: 1, fontSize: 11, lineHeight: 17, color: tokens.colors.danger },
    hint: { fontSize: 10.5, color: tokens.colors.fg3, textAlign: 'center' },
    lessonRow: {
      minHeight: 58,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 12,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    lessonRowActive: { backgroundColor: tokens.colors.surface2 },
    pressed: { opacity: 0.8 },
    playIcon: {
      width: 30,
      height: 30,
      borderRadius: 15,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface,
    },
    lessonMain: { flex: 1, gap: 3 },
    lessonTitle: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    lessonMeta: { fontSize: 11, color: tokens.colors.fg3 },
  });
}
