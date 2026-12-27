/**
 * 其它作业：老师说明、0~5 张图片、学生说明、提交与截止前重复提交。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Image, Pressable, StyleSheet, Text, View } from 'react-native';
import { assignmentsApi } from '../../../api/assignments';
import { errorMessage } from '../../../api/client';
import {
  compressImageForUpload,
  putToPresignedUrl,
  resolveStorageUrl,
} from '../../../api/storage';
import type { AssignmentDetail, AssignmentOther } from '../../../api/types';
import {
  Card,
  EmptyState,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  SectionHeader,
  StatusTag,
  TextField,
  type StatusTone,
} from '../../../components/base';
import { pickImages } from '../../../media';
import { useConfirm, useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import { formatDateTime } from '../../../utils/format';

const MAX_FILES = 5;
const MAX_NOTE = 500;

function statusMeta(status: number): { label: string; tone: StatusTone } {
  return status === 1
    ? { label: '已提交', tone: 'success' }
    : { label: '未提交', tone: 'neutral' };
}

export default function OtherAssignmentScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const assignmentId = typeof params.id === 'string' ? params.id : '';
  const [other, setOther] = useState<AssignmentOther | null>(null);
  const [detail, setDetail] = useState<AssignmentDetail | null>(null);
  const [note, setNote] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [uploading, setUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState<{ done: number; total: number } | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const uploadingRef = useRef(false);
  const submittingRef = useRef(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [otherState, detailState] = await Promise.all([
        assignmentsApi.other(assignmentId),
        assignmentsApi.detail(assignmentId),
      ]);
      setOther(otherState);
      setDetail(detailState);
      setNote(otherState.note ?? '');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [assignmentId]);

  useEffect(() => {
    void load();
  }, [load]);

  const canModify = other?.canModify === true;
  const files = other?.files ?? [];
  const status = statusMeta(other?.status ?? 0);
  const uploadLabel = uploadProgress
    ? `上传中 ${uploadProgress.done}/${uploadProgress.total}…`
    : '上传中…';

  const addImages = async (source: 'camera' | 'library') => {
    if (!canModify || uploadingRef.current || submittingRef.current) {
      return;
    }
    const remaining = MAX_FILES - files.length;
    if (remaining <= 0) {
      return;
    }
    uploadingRef.current = true;
    try {
      const picked = await pickImages(source, remaining);
      if (picked.permissionDenied) {
        toast(source === 'camera' ? '请允许使用相机后再试' : '请允许访问相册后再试');
        return;
      }
      if (picked.error) {
        toast(picked.error);
        return;
      }
      const images = picked.images.slice(0, remaining);
      if (images.length === 0) {
        return;
      }
      setUploading(true);
      setUploadProgress({ done: 0, total: images.length });
      let uploaded = 0;
      try {
        for (let index = 0; index < images.length; index += 1) {
          setUploadProgress({ done: index, total: images.length });
          const prepared = await compressImageForUpload(images[index]);
          const grant = await assignmentsApi.requestOtherUpload(assignmentId, {
            fileName: prepared.name,
            contentType: prepared.mimeType,
            size: prepared.size,
          });
          await putToPresignedUrl(grant.url, prepared.uri, prepared.mimeType);
          const next = await assignmentsApi.completeOtherUpload(assignmentId, grant.uploadToken);
          uploaded += 1;
          setOther(next);
          setUploadProgress({ done: uploaded, total: images.length });
        }
        toast(images.length === 1 ? '图片已上传' : `已上传 ${uploaded} 张图片`);
      } catch (err) {
        toast(uploaded > 0
          ? `已上传 ${uploaded} 张，其余上传失败：${errorMessage(err)}`
          : errorMessage(err));
      } finally {
        setUploading(false);
        setUploadProgress(null);
      }
    } finally {
      uploadingRef.current = false;
    }
  };

  const removeFile = async (fileId: string) => {
    if (!canModify || uploadingRef.current || submittingRef.current) {
      return;
    }
    const confirmed = await confirm({
      title: '删除附件',
      message: '删除后需要重新上传，可修改后重新提交。',
      confirmText: '删除',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    try {
      const next = await assignmentsApi.deleteOtherFile(assignmentId, fileId);
      setOther(next);
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  const submit = async () => {
    if (!canModify || submittingRef.current || uploadingRef.current) {
      return;
    }
    submittingRef.current = true;
    try {
      setSubmitting(true);
      try {
        const next = await assignmentsApi.submitOther(assignmentId, note.trim());
        setOther(next);
        setNote(next.note ?? '');
        toast('已提交');
      } catch (err) {
        toast(errorMessage(err));
      } finally {
        setSubmitting(false);
      }
    } finally {
      submittingRef.current = false;
    }
  };

  if (loading) {
    return <LoadingScreen text="正在加载其它作业…" />;
  }
  if (error || !other || !detail) {
    return (
      <Page header={<NavBar title="其它作业" onBack={() => router.back()} />}>
        <ErrorState message={error || '其它作业加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const footerHint = other.status === 0
    ? '0 张图片也能提交，截止前可随时修改'
    : '已提交；截止前可修改后重新提交';

  return (
    <Page
      header={
        <NavBar
          title="其它作业"
          subtitle={detail.title}
          onBack={() => router.back()}
          rightText="刷新"
          onRight={() => void load()}
        />
      }
      footer={
        <View style={styles.footer}>
          {canModify ? (
            <>
              <Text style={styles.footerHint}>{footerHint}</Text>
              <PrimaryButton
                title={submitting ? '提交中…' : other.status === 0 ? '提交' : '重新提交'}
                onPress={() => void submit()}
                loading={submitting}
                disabled={uploading}
                block
              />
            </>
          ) : (
            <Text style={styles.closed}>作业已截止，只能查看</Text>
          )}
        </View>
      }
    >
      <Card padding={16} style={styles.card}>
        <View style={styles.headRow}>
          <Text style={styles.teacherTitle}>老师说明</Text>
          <StatusTag tone={status.tone}>{status.label}</StatusTag>
        </View>
        <Text style={styles.teacherNote}>
          {detail.otherDescription?.trim() || '按老师要求完成，可不传附件直接提交。'}
        </Text>
        <Text style={styles.deadline}>截止 {formatDateTime(detail.dueAt)}</Text>
      </Card>

      <SectionHeader title="附件" rightNode={<Text style={styles.count}>{files.length}/{MAX_FILES}</Text>} />
      <Card padding={14}>
        {files.length === 0 ? (
          <EmptyState
            title="还没有附件"
            description="最多 5 张图片，0 张也能提交；支持拍照或从相册多选。"
            icon="image"
          />
        ) : (
          <View style={styles.grid}>
            {files.map((file) => (
              <View key={file.id} style={styles.thumbWrap}>
                {file.url ? (
                  <Image source={{ uri: resolveStorageUrl(file.url) }} style={styles.thumb} resizeMode="cover" />
                ) : (
                  <View style={[styles.thumb, styles.thumbPlaceholder]}>
                    <Text style={styles.thumbText}>图片</Text>
                  </View>
                )}
                {canModify ? (
                  <Pressable style={styles.remove} onPress={() => void removeFile(file.id)} hitSlop={8}>
                    <Text style={styles.removeText}>×</Text>
                  </Pressable>
                ) : null}
              </View>
            ))}
          </View>
        )}
        {canModify && files.length < MAX_FILES ? (
          <>
            <View style={styles.uploadRow}>
              <SecondaryButton
                title={uploading ? uploadLabel : '拍照上传'}
                onPress={() => void addImages('camera')}
                disabled={uploading || submitting}
                style={styles.uploadButton}
              />
              <SecondaryButton
                title={uploading ? '上传中…' : '从相册选择'}
                onPress={() => void addImages('library')}
                disabled={uploading || submitting}
                style={styles.uploadButton}
              />
            </View>
            <Text style={styles.hint}>
              最多 5 张图片，可多次拍照或从相册一次多选；单张不超过 20MB。
            </Text>
          </>
        ) : null}
        {canModify && files.length >= MAX_FILES ? (
          <Text style={styles.hint}>已上传 5 张，已达上限</Text>
        ) : null}
      </Card>

      <SectionHeader title="我的说明" />
      <Card padding={14}>
        <TextField
          value={note}
          onChangeText={(value) => setNote(value.slice(0, MAX_NOTE))}
          placeholder="写一点说明，比如听写了几遍、哪几个词容易错…"
          multiline
          editable={canModify}
          maxLength={MAX_NOTE}
          hint={`${note.length}/${MAX_NOTE}`}
        />
        {!canModify ? <Text style={styles.hint}>作业已截止，不能修改说明。</Text> : null}
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 10 },
    headRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
    teacherTitle: { fontSize: 14, fontWeight: '700', color: tokens.colors.fg },
    teacherNote: { fontSize: 13, lineHeight: 20, color: tokens.colors.fg2 },
    deadline: { fontSize: 11, color: tokens.colors.fg3 },
    count: { fontSize: 12, color: tokens.colors.fg3 },
    grid: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    thumbWrap: { width: '31%', aspectRatio: 1 },
    thumb: { width: '100%', height: '100%', borderRadius: tokens.radius.thumb, backgroundColor: tokens.colors.surface2 },
    thumbPlaceholder: { alignItems: 'center', justifyContent: 'center' },
    thumbText: { fontSize: 11, color: tokens.colors.fg3 },
    remove: {
      position: 'absolute',
      right: -4,
      top: -4,
      width: 22,
      height: 22,
      borderRadius: 11,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.danger,
    },
    removeText: { fontSize: 14, lineHeight: 16, fontWeight: '700', color: '#FFFFFF' },
    uploadRow: { flexDirection: 'row', gap: 8, paddingTop: 6 },
    uploadButton: { flex: 1 },
    hint: { fontSize: 11, color: tokens.colors.fg3 },
    footer: { paddingTop: 8, alignItems: 'center', gap: 6 },
    footerHint: { fontSize: 11, color: tokens.colors.fg3, textAlign: 'center' },
    closed: { fontSize: 12, color: tokens.colors.fg3, paddingVertical: 10 },
  });
}
