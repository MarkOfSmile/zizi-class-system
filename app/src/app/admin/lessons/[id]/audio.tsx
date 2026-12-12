/**
 * 示范音频：上传整段录音、自动定位后逐句试听与拖动微调。
 */
import * as DocumentPicker from 'expo-document-picker';
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../api/client';
import { adminApi } from '../../../../api/admin';
import { lessonsApi } from '../../../../api/lessons';
import type { AdminLessonDetail } from '../../../../api/types';
import {
  Card,
  ErrorState,
  Icon,
  LoadingBlock,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  SectionHeader,
  StatusTag,
} from '../../../../components/base';
import { TimingEditor } from '../../../../components/admin/TimingEditor';
import {
  AUDIO_FORMAT_MESSAGE,
  audioMimeType,
  isSupportedAudioFile,
} from '../../../../components/admin/audioFile';
import { firstParam } from '../../../../components/admin/nav';
import {
  buildTimingRows,
  formatAudioSize,
  toTimingPayload,
  validateTimingRows,
  type TimingRow,
} from '../../../../components/admin/timing';
import { useDemoAudio, type DemoAudioSource } from '../../../../media';
import { useConfirm, useToast } from '../../../../ui/feedback';
import { useTheme } from '../../../../ui/theme';

export default function AdminLessonAudioScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id?: string | string[] }>();
  const lessonId = firstParam(params.id);
  const [lesson, setLesson] = useState<AdminLessonDetail | null>(null);
  const [timings, setTimings] = useState<TimingRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [saving, setSaving] = useState(false);
  const [estimatedCount, setEstimatedCount] = useState(0);
  const loadedIdRef = useRef<string | null>(null);
  const estimateTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const load = useCallback(async () => {
    if (!lessonId) {
      setError('课文信息缺失，请返回重试');
      setLoading(false);
      return;
    }
    const showLoading = loadedIdRef.current !== lessonId;
    if (showLoading) {
      setLoading(true);
    }
    setError('');
    try {
      const detail = await adminApi.lessons.detail(lessonId);
      setLesson(detail);
      setTimings(buildTimingRows(detail.sentences));
      loadedIdRef.current = lessonId;
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [lessonId]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  useEffect(() => () => {
    if (estimateTimerRef.current !== null) {
      clearTimeout(estimateTimerRef.current);
      estimateTimerRef.current = null;
    }
  }, []);

  const hasAudio = Boolean(lesson?.audioFileName);
  const durationMs = lesson?.audioDurationMs ?? 0;
  const audioSource = useMemo<DemoAudioSource | null>(() => {
    if (!lesson?.audioFileName || !lessonId) {
      return null;
    }
    const audioVersion = lesson.audioVersion
      || `lesson-${lessonId}-${lesson.audioUploadedAt || 'unknown'}`;
    return {
      audioVersion,
      loadLink: async () => {
        const link = await lessonsApi.fetchAudio(lessonId);
        return {
          url: link.url,
          size: link.size,
          contentType: link.contentType,
          fileName: link.fileName,
        };
      },
    };
  }, [lesson?.audioFileName, lesson?.audioVersion, lesson?.audioUploadedAt, lessonId]);
  const demoAudio = useDemoAudio(audioSource);

  const pickAndUpload = async () => {
    if (!lesson || uploading || saving) {
      return;
    }
    if (lesson.audioFileName) {
      const confirmed = await confirm({
        title: '替换音频',
        message: '替换后将重新自动定位，现有时间微调会被覆盖',
        confirmText: '替换',
        danger: true,
      });
      if (!confirmed) {
        return;
      }
    }

    let picked: DocumentPicker.DocumentPickerResult;
    try {
      picked = await DocumentPicker.getDocumentAsync({
        type: '*/*',
        copyToCacheDirectory: true,
        multiple: false,
      });
    } catch {
      toast('选择文件失败，请重试');
      return;
    }
    if (picked.canceled) {
      return;
    }
    const asset = picked.assets[0];
    if (!asset) {
      toast('没有选中文件，请重试');
      return;
    }
    if (!isSupportedAudioFile(asset.name, asset.size)) {
      toast(AUDIO_FORMAT_MESSAGE);
      return;
    }

    setUploading(true);
    setProgress(0);
    try {
      const result = await adminApi.uploadAudio(
        lessonId,
        {
          uri: asset.uri,
          name: asset.name,
          mimeType: asset.mimeType || audioMimeType(asset.name),
          size: asset.size,
        },
        setProgress,
      );
      // 登记接口返回最新的课文详情与时间轴，直接用于刷新页面并显示估算句数。
      const { estimatedCount: estimated = 0, ...detail } = result;
      setLesson(detail);
      setTimings(buildTimingRows(detail.sentences));
      setEstimatedCount(estimated);
      toast(`已自动定位 ${detail.sentences.length} 句`);
      if (estimateTimerRef.current !== null) {
        clearTimeout(estimateTimerRef.current);
        estimateTimerRef.current = null;
      }
      if (estimated > 0) {
        estimateTimerRef.current = setTimeout(() => {
          estimateTimerRef.current = null;
          toast(`其中 ${estimated} 句为估算，请预览确认`);
        }, 2400);
      }
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setUploading(false);
    }
  };

  const changeTiming = useCallback(
    (sentenceId: string, patch: Partial<Pick<TimingRow, 'startMs' | 'endMs'>>) => {
      setTimings((current) => current.map((row) => (
        row.sentenceId === sentenceId ? { ...row, ...patch } : row
      )));
    },
    [],
  );

  const playRow = (row: TimingRow) => {
    if (!hasAudio) {
      toast('请先上传示范音频');
      return;
    }
    const startMs = row.startMs ?? 0;
    const endMs = row.endMs ?? durationMs;
    if (endMs <= startMs) {
      toast('时间轴参数不合法');
      return;
    }
    demoAudio.playRange(startMs, endMs);
  };

  const save = async () => {
    if (!lesson) {
      return;
    }
    if (!durationMs) {
      toast('请先上传示范音频');
      return;
    }
    const timingIds = new Set(timings.map((row) => row.sentenceId));
    const complete = timings.length === lesson.sentences.length
      && lesson.sentences.every((sentence) => timingIds.has(sentence.id));
    if (!complete || !validateTimingRows(timings, durationMs)) {
      toast('时间轴参数不合法');
      return;
    }
    setSaving(true);
    try {
      const detail = await adminApi.saveTimings(lessonId, toTimingPayload(timings));
      setLesson(detail);
      setTimings(buildTimingRows(detail.sentences));
      setEstimatedCount(0);
      if (estimateTimerRef.current !== null) {
        clearTimeout(estimateTimerRef.current);
        estimateTimerRef.current = null;
      }
      toast('时间轴已保存');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const footer = lesson && !loading && !error ? (
    <View style={styles.footer}>
      <View testID="admin-audio-upload" style={styles.footerSecondary}>
        <SecondaryButton
          title={hasAudio ? '重新上传' : '上传示范音频'}
          onPress={pickAndUpload}
          loading={uploading}
          disabled={saving}
          block
        />
      </View>
      <View testID="admin-audio-save" style={styles.footerPrimary}>
        <PrimaryButton
          title="保存"
          onPress={save}
          loading={saving}
          disabled={uploading}
          block
        />
      </View>
    </View>
  ) : undefined;

  return (
    <Page
      header={
        <NavBar
          title="示范音频"
          subtitle={lesson?.title}
          onBack={() => router.back()}
        />
      }
      footer={footer}
    >
      {loading ? (
        <LoadingBlock text="正在加载示范音频…" />
      ) : error ? (
        <ErrorState message={error} onRetry={load} />
      ) : lesson ? (
        <>
          <Card padding={tokens.spacing.page} style={styles.fileCard}>
            {hasAudio ? (
              <>
                <View style={styles.fileRow}>
                  <View style={styles.fileIcon}>
                    <Icon name="wave" color={tokens.colors.accent} size={24} />
                  </View>
                  <View style={styles.fileInfo}>
                    <Text style={styles.fileName} numberOfLines={2}>
                      {lesson.audioFileName}
                    </Text>
                    <Text style={styles.fileMeta}>
                      {[formatAudioSize(lesson.audioSize), `共 ${lesson.sentences.length} 句`]
                        .filter(Boolean)
                        .join(' · ')}
                    </Text>
                  </View>
                  <StatusTag tone="success">已上传</StatusTag>
                </View>
                <Text
                  style={[
                    styles.fileStatus,
                    lesson.audioReady ? styles.statusReady : styles.statusPending,
                  ]}
                >
                  {lesson.audioReady
                    ? '时间轴已就绪'
                    : '部分句子未定位，请在下方手动调整'}
                </Text>
              </>
            ) : (
              <View style={styles.fileRow}>
                <View style={styles.fileIcon}>
                  <Icon name="wave" color={tokens.colors.fg3} size={24} />
                </View>
                <View style={styles.fileInfo}>
                  <Text style={styles.fileName}>尚未上传示范音频</Text>
                  <Text style={styles.fileMeta}>
                    共 {lesson.sentences.length} 句 · 上传后会自动定位每句时间
                  </Text>
                </View>
              </View>
            )}
          </Card>

          {uploading ? (
            <Card padding={tokens.spacing.page} style={styles.progressCard}>
              <View style={styles.progressHeader}>
                <Text style={styles.progressLabel}>正在上传示范音频</Text>
                <Text style={styles.progressValue}>{progress}%</Text>
              </View>
              <View style={styles.progressTrack}>
                <View style={[styles.progressFill, { width: `${progress}%` }]} />
              </View>
            </Card>
          ) : null}

          {estimatedCount > 0 ? (
            <Text style={styles.estimateNotice}>
              其中 {estimatedCount} 句为估算，请预览确认
            </Text>
          ) : null}

          {demoAudio.downloading ? (
            <View style={styles.downloadRow}>
              <Text style={styles.downloadText}>试听音频下载中 {demoAudio.downloadPercent}%</Text>
              <View style={styles.progressTrack}>
                <View style={[styles.progressFill, { width: `${demoAudio.downloadPercent}%` }]} />
              </View>
            </View>
          ) : null}

          {durationMs > 0 ? (
            <>
              <SectionHeader
                title="逐句试听与时间"
                rightNode={<Text style={styles.sectionHint}>拖动两端可微调</Text>}
              />
              <TimingEditor
                rows={timings}
                durationMs={durationMs}
                onPlay={playRow}
                onChange={changeTiming}
                disabled={uploading || saving || demoAudio.downloading}
              />
            </>
          ) : (
            <Text style={styles.uploadHint}>
              上传示范音频后，可在这里逐句试听并微调时间。
            </Text>
          )}

          {demoAudio.error ? (
            <View style={styles.playErrorRow}>
              <Text style={styles.playError}>{demoAudio.error}</Text>
              <SecondaryButton title="重试" compact onPress={demoAudio.retry} />
            </View>
          ) : null}
        </>
      ) : null}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    footer: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: tokens.spacing.gap,
      paddingHorizontal: tokens.spacing.page,
      paddingVertical: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    footerSecondary: { flex: 1 },
    footerPrimary: { flex: 1.4 },
    fileCard: { gap: tokens.spacing.gap },
    fileRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: tokens.spacing.gap12,
    },
    fileIcon: {
      width: 44,
      height: 44,
      borderRadius: tokens.radius.thumb,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface2,
    },
    fileInfo: { flex: 1, minWidth: 0, gap: 4 },
    fileName: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    fileMeta: { fontSize: 11.5, color: tokens.colors.fg3 },
    fileStatus: { fontSize: 12, lineHeight: 18 },
    statusReady: { color: tokens.colors.success },
    statusPending: { color: tokens.colors.pending },
    progressCard: { gap: tokens.spacing.gap },
    progressHeader: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: tokens.spacing.gap,
    },
    progressLabel: { fontSize: 12.5, color: tokens.colors.fg2 },
    progressValue: {
      fontSize: 12.5,
      fontWeight: '600',
      color: tokens.colors.accent,
      fontVariant: ['tabular-nums'],
    },
    progressTrack: {
      height: 6,
      borderRadius: tokens.radius.pill,
      overflow: 'hidden',
      backgroundColor: tokens.colors.surface3,
    },
    progressFill: {
      height: 6,
      borderRadius: tokens.radius.pill,
      backgroundColor: tokens.colors.accent,
    },
    estimateNotice: {
      paddingHorizontal: 2,
      fontSize: 12,
      lineHeight: 18,
      color: tokens.colors.pending,
    },
    sectionHint: { fontSize: 11, color: tokens.colors.fg3 },
    uploadHint: {
      paddingHorizontal: 2,
      fontSize: 12,
      lineHeight: 19,
      color: tokens.colors.fg3,
    },
    playErrorRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 8,
      paddingHorizontal: 2,
    },
    playError: {
      flex: 1,
      fontSize: 12,
      lineHeight: 18,
      color: tokens.colors.danger,
    },
    downloadRow: { gap: 6, paddingHorizontal: 2 },
    downloadText: { fontSize: 12, color: tokens.colors.fg3 },
  });
}
