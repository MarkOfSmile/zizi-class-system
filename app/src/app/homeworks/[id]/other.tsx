/**
 * 其它作业：老师说明、0~5 张图片、学生说明、提交与批改结果。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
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
import { pickImage } from '../../../media';
import { useConfirm, useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import { formatDateTime } from '../../../utils/format';

const MAX_FILES = 5;
const MAX_NOTE = 500;

function statusMeta(status: number): { label: string; tone: StatusTone } {
  switch (status) {
    case 1:
      return { label: '待批改', tone: 'pending' };
    case 2:
      return { label: '已通过', tone: 'success' };
    case 3:
      return { label: '未通过', tone: 'danger' };
    default:
      return { label: '未提交', tone: 'neutral' };
  }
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
  const [submitting, setSubmitting] = useState(false);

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

  const addImage = async (source: 'camera' | 'library') => {
    if (!canModify || files.length >= MAX_FILES || uploading) {
      return;
    }
    const picked = await pickImage(source);
    if (picked.permissionDenied) {
      toast(source === 'camera' ? '请允许使用相机后再试' : '请允许访问相册后再试');
      return;
    }
    if (picked.error) {
      toast(picked.error);
      return;
    }
    if (!picked.image) {
      return;
    }
    setUploading(true);
    try {
      const prepared = await compressImageForUpload(picked.image);
      const grant = await assignmentsApi.requestOtherUpload(assignmentId, {
        fileName: prepared.name,
        contentType: prepared.mimeType,
        size: prepared.size,
      });
      await putToPresignedUrl(grant.url, prepared.uri, prepared.mimeType);
      const next = await assignmentsApi.completeOtherUpload(assignmentId, grant.uploadToken);
      setOther(next);
      setNote(next.note ?? '');
      toast('图片已上传');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setUploading(false);
    }
  };

  const removeFile = async (fileId: string) => {
    if (!canModify) {
      return;
    }
    const confirmed = await confirm({
      title: '删除附件',
      message: '删除后需要重新上传；已经批改的作业会回到待批改。',
      confirmText: '删除',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    try {
      const next = await assignmentsApi.deleteOtherFile(assignmentId, fileId);
      setOther(next);
      setNote(next.note ?? '');
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  const submit = async () => {
    if (!canModify || submitting) {
      return;
    }
    if (other && (other.status === 2 || other.status === 3)) {
      const confirmed = await confirm({
        title: '重新提交',
        message: '重新提交后老师需要重新批改，原来的通过/不通过结果会作废。',
        confirmText: '继续提交',
      });
      if (!confirmed) {
        return;
      }
    }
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
            <PrimaryButton
              title={submitting ? '提交中…' : '提交'}
              onPress={() => void submit()}
              loading={submitting}
              disabled={uploading}
              block
            />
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
            description="最多 5 张图片，0 张也能提交。"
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
          <View style={styles.uploadRow}>
            <SecondaryButton
              title={uploading ? '上传中…' : '拍照上传'}
              onPress={() => void addImage('camera')}
              disabled={uploading}
              style={styles.uploadButton}
            />
            <SecondaryButton
              title="从相册选择"
              onPress={() => void addImage('library')}
              disabled={uploading}
              style={styles.uploadButton}
            />
          </View>
        ) : null}
        {canModify && files.length >= MAX_FILES ? (
          <Text style={styles.hint}>最多上传 5 份附件</Text>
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

      {other.status >= 2 ? (
        <Card padding={16} style={styles.card}>
          <View style={styles.headRow}>
            <Text style={styles.teacherTitle}>批改结果</Text>
            <StatusTag tone={status.tone}>{status.label}</StatusTag>
          </View>
          <Text style={styles.score}>{other.manualScore ?? '—'}</Text>
          <Text style={styles.scoreLabel}>人工分</Text>
          {other.gradedAt ? <Text style={styles.hint}>批改时间 {formatDateTime(other.gradedAt)}</Text> : null}
        </Card>
      ) : null}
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
    footer: { paddingTop: 8, alignItems: 'center' },
    closed: { fontSize: 12, color: tokens.colors.fg3, paddingVertical: 10 },
    score: { fontSize: 40, fontWeight: '700', color: tokens.colors.fg, textAlign: 'center' },
    scoreLabel: { fontSize: 11, color: tokens.colors.fg3, textAlign: 'center' },
  });
}
