/**
 * 写任务：查看要求、拍照/相册上传（最多 6 张）、提交与查看批改结果。
 *
 * <p>拍照走自绘相机页 {@code /homeworks/[id]/camera}，照片只写 App 缓存、
 * 不进系统相册；返回本页后从一次性交接区取走并立即上传。相册仍走 expo-image-picker。</p>
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ActivityIndicator, Image, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import {
  compressImageForUpload,
  putToPresignedUrl,
  resolveStorageUrl,
} from '../../../api/storage';
import { studentHomeworksApi } from '../../../api/studentHomeworks';
import type { HomeworkDetail, HomeworkWritingState } from '../../../api/types';
import {
  Card,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  StatusTag,
} from '../../../components/base';
import { pickImage, type PickedImage, type ImagePickSource } from '../../../media';
import { takeCapturedPhoto } from '../../../media/capturedPhoto';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import { writingStatusText } from '../../../utils/week';

const PHOTO_LIMIT = 6;

export default function WritingTaskScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const homeworkId = typeof params.id === 'string' ? params.id : '';
  const [detail, setDetail] = useState<HomeworkDetail | null>(null);
  const [writing, setWriting] = useState<HomeworkWritingState | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [uploading, setUploading] = useState(false);
  const [uploadPercent, setUploadPercent] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const photoReloadAtRef = useRef(0);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await studentHomeworksApi.detail(homeworkId);
      setDetail(result);
      setWriting(result.writing);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [homeworkId]);

  useEffect(() => {
    void load();
  }, [load]);

  /** 照片直链过期后加载失败：重新拉详情换新地址，30 秒内只重试一次避免循环。 */
  const reloadPhotos = useCallback(() => {
    const now = Date.now();
    if (now - photoReloadAtRef.current < 30_000) {
      return;
    }
    photoReloadAtRef.current = now;
    void load();
  }, [load]);

  // 拍照与相册选图统一在这里压缩，再申请登记、直传、登记。
  const uploadPicked = useCallback(async (image: PickedImage) => {
    setUploading(true);
    setUploadPercent(0);
    try {
      const prepared = await compressImageForUpload(image);
      const grant = await studentHomeworksApi.requestPhotoUpload(homeworkId, {
        fileName: prepared.name,
        contentType: prepared.mimeType,
        size: prepared.size,
      });
      await putToPresignedUrl(grant.url, prepared.uri, prepared.mimeType, setUploadPercent);
      const result = await studentHomeworksApi.completePhotoUpload(homeworkId, grant.uploadToken);
      setWriting(result);
      toast('照片已上传');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setUploading(false);
      setUploadPercent(0);
    }
  }, [homeworkId, toast]);

  // 相机页返回：取走一次性交接的照片并立即上传
  useFocusEffect(
    useCallback(() => {
      const image = takeCapturedPhoto();
      if (image) {
        void uploadPicked(image);
      }
    }, [uploadPicked]),
  );

  const addPhoto = async (source: ImagePickSource | 'camera-page') => {
    if (!writing || uploading) {
      return;
    }
    if (writing.photos.length >= PHOTO_LIMIT) {
      toast('最多上传 6 张照片');
      return;
    }
    if (source === 'camera-page') {
      // 自绘相机页拍照，替代 expo-image-picker 系统相机弹层（iOS 27 黑屏问题）
      router.push(`/homeworks/${homeworkId}/camera`);
      return;
    }
    const picked = await pickImage(source);
    if (picked.permissionDenied) {
      toast(source === 'camera' ? '需要相机权限才能拍照' : '需要相册权限才能选择照片');
      return;
    }
    if (picked.error) {
      toast(picked.error);
      return;
    }
    if (!picked.image) {
      return;
    }
    await uploadPicked(picked.image);
  };

  const removePhoto = async (photoId: string) => {
    try {
      setWriting(await studentHomeworksApi.deletePhoto(homeworkId, photoId));
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  const submit = async () => {
    if (!writing || submitting) {
      return;
    }
    if (writing.photos.length === 0) {
      toast('请至少上传一张书写照片');
      return;
    }
    setSubmitting(true);
    try {
      setWriting(await studentHomeworksApi.submitWriting(homeworkId));
      toast('书写作业已提交');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return <LoadingScreen text="正在加载写任务…" />;
  }

  if (error || !detail || !writing) {
    return (
      <Page header={<NavBar title="写" onBack={() => router.back()} />}>
        <ErrorState message={error || '写任务加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const statusTone =
    writing.status === 2 ? 'success' : writing.status === 3 ? 'danger' : writing.status === 1 ? 'pending' : 'neutral';

  return (
    <Page
      header={<NavBar title="写" subtitle={detail.title} onBack={() => router.back()} />}
      footer={
        <View style={styles.footer}>
          <Text style={styles.footerHint}>最多 6 张，上传时自动压缩</Text>
          <PrimaryButton
            title={writing.status === 0 ? '提交书写作业' : '重新提交'}
            onPress={() => void submit()}
            loading={submitting}
            disabled={uploading}
            block
          />
        </View>
      }
    >
      <Card padding={16} style={styles.card}>
        <View style={styles.head}>
          <Text style={styles.label}>老师要求</Text>
          <StatusTag tone={statusTone}>{writingStatusText(writing.status)}</StatusTag>
        </View>
        <Text style={styles.requirement}>{detail.writingRequirement}</Text>
        {writing.status === 3 ? (
          <Text style={styles.rejectTip}>老师打回了这次书写，请订正后替换照片重新提交。</Text>
        ) : null}
        {writing.status === 2 ? (
          <Text style={styles.passTip}>老师已通过，替换照片会重新回到待批改。</Text>
        ) : null}
      </Card>

      <Card padding={16} style={styles.card}>
        <View style={styles.head}>
          <Text style={styles.label}>书写照片 {writing.photos.length}/{PHOTO_LIMIT}</Text>
          {uploading ? <Text style={styles.percent}>上传中 {uploadPercent}%</Text> : null}
        </View>
        <View style={styles.grid}>
          {writing.photos.map((photo) => (
            <View key={photo.id} style={styles.photoWrap}>
              <Image
                key={`${photo.id}-${photo.expiresAt}`}
                source={{ uri: resolveStorageUrl(photo.url) }}
                style={styles.photo}
                resizeMode="cover"
                onError={reloadPhotos}
              />
              <Pressable onPress={() => void removePhoto(photo.id)} style={styles.remove} hitSlop={8}>
                <Text style={styles.removeText}>×</Text>
              </Pressable>
            </View>
          ))}
          {writing.photos.length < PHOTO_LIMIT ? (
            <View style={styles.addWrap}>
              <Pressable
                onPress={() => void addPhoto('camera-page')}
                disabled={uploading}
                style={({ pressed }) => [styles.addButton, pressed && styles.pressed]}
              >
                <Text style={styles.addIcon}>＋</Text>
                <Text style={styles.addText}>拍照</Text>
              </Pressable>
              <Pressable
                onPress={() => void addPhoto('library')}
                disabled={uploading}
                style={({ pressed }) => [styles.addButton, pressed && styles.pressed]}
              >
                <Text style={styles.addIcon}>▣</Text>
                <Text style={styles.addText}>相册</Text>
              </Pressable>
            </View>
          ) : null}
        </View>
        {uploading ? <ActivityIndicator color={tokens.colors.accent} /> : null}
        {writing.status !== 0 ? (
          <SecondaryButton title="重新上传照片" onPress={() => void addPhoto('library')} compact />
        ) : null}
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 12 },
    head: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
    label: { fontSize: 12, color: tokens.colors.fg3 },
    requirement: { fontSize: 14, lineHeight: 23, color: tokens.colors.fg },
    rejectTip: { fontSize: 12, lineHeight: 19, color: tokens.colors.danger },
    passTip: { fontSize: 12, lineHeight: 19, color: tokens.colors.success },
    percent: { fontSize: 11, color: tokens.colors.accent },
    grid: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    photoWrap: { width: '31%', aspectRatio: 3 / 4 },
    photo: { width: '100%', height: '100%', borderRadius: tokens.radius.thumb, backgroundColor: tokens.colors.surface2 },
    remove: {
      position: 'absolute',
      top: 4,
      right: 4,
      width: 22,
      height: 22,
      borderRadius: 11,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: 'rgba(0,0,0,.55)',
    },
    removeText: { color: '#FFFFFF', fontSize: 14, lineHeight: 16 },
    addWrap: { width: '31%', aspectRatio: 3 / 4, gap: 6 },
    addButton: {
      flex: 1,
      alignItems: 'center',
      justifyContent: 'center',
      gap: 2,
      borderRadius: tokens.radius.thumb,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
      backgroundColor: tokens.colors.surface2,
    },
    pressed: { opacity: 0.8 },
    addIcon: { fontSize: 20, color: tokens.colors.fg2 },
    addText: { fontSize: 11, color: tokens.colors.fg2 },
    footer: {
      gap: 8,
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
    footerHint: { textAlign: 'center', fontSize: 11, color: tokens.colors.fg3 },
  });
}
