/**
 * 老师直接批改书写：查看某个学生本次作业的照片并标记通过/不通过。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Image, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../api/client';
import { resolveStorageUrl } from '../../../../api/storage';
import { teacherApi } from '../../../../api/teacher';
import type { TeacherWritingDetail } from '../../../../api/types';
import {
  Card,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  StatusTag,
} from '../../../../components/base';
import { useToast } from '../../../../ui/feedback';
import { useTheme } from '../../../../ui/theme';
import { formatDateTime } from '../../../../utils/format';
import { writingStatusText } from '../../../../utils/week';

export default function TeacherGradingDetailScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ homeworkId: string; memberId: string }>();
  const homeworkId = typeof params.homeworkId === 'string' ? params.homeworkId : '';
  const memberId = typeof params.memberId === 'string' ? params.memberId : '';
  const [detail, setDetail] = useState<TeacherWritingDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [grading, setGrading] = useState(false);
  const photoReloadAtRef = useRef(0);

  const load = useCallback(async () => {
    setError('');
    try {
      setDetail(await teacherApi.grading.writing(homeworkId, memberId));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [homeworkId, memberId]);

  useEffect(() => {
    void load();
  }, [load]);

  /** 照片直链过期后重新拉详情换新地址，30 秒内只重试一次避免循环。 */
  const reloadPhotos = useCallback(() => {
    const now = Date.now();
    if (now - photoReloadAtRef.current < 30_000) {
      return;
    }
    photoReloadAtRef.current = now;
    void load();
  }, [load]);

  const grade = async (passed: boolean) => {
    setGrading(true);
    try {
      const writing = await teacherApi.gradeWriting(homeworkId, memberId, passed);
      setDetail((current) => (current ? { ...current, writing } : current));
      toast(passed ? '已标记通过' : '已标记不通过');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setGrading(false);
    }
  };

  if (loading) {
    return <LoadingScreen text="正在加载书写作业…" />;
  }

  if (error || !detail) {
    return (
      <Page header={<NavBar title="批改书写" onBack={() => router.back()} />}>
        <ErrorState message={error || '书写作业加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const { writing } = detail;

  return (
    <Page
      header={
        <NavBar
          title="批改书写"
          subtitle={`${detail.studentName} · ${detail.className}`}
          onBack={() => router.back()}
        />
      }
    >
      <Card padding={16} style={styles.card}>
        <View style={styles.head}>
          <Text style={styles.homeworkTitle} numberOfLines={2}>
            {detail.homeworkTitle}
          </Text>
          <StatusTag
            tone={writing.status === 2 ? 'success' : writing.status === 3 ? 'danger' : 'pending'}
          >
            {writingStatusText(writing.status)}
          </StatusTag>
        </View>
        <Text style={styles.time}>
          {writing.submittedAt ? `提交于 ${formatDateTime(writing.submittedAt)}` : '尚未提交'}
          {writing.gradedAt ? ` · 批改于 ${formatDateTime(writing.gradedAt)}` : ''}
        </Text>

        {writing.photos.length > 0 ? (
          <View style={styles.photoGrid}>
            {writing.photos.map((photo) => (
              <Image
                key={`${photo.id}-${photo.expiresAt}`}
                source={{ uri: resolveStorageUrl(photo.url) }}
                style={styles.photo}
                resizeMode="cover"
                onError={reloadPhotos}
              />
            ))}
          </View>
        ) : (
          <Text style={styles.emptyText}>学生还没有提交书写照片</Text>
        )}

        {writing.status !== 0 ? (
          <View style={styles.gradeRow}>
            <SecondaryButton
              title="不通过"
              compact
              disabled={grading}
              onPress={() => void grade(false)}
              style={styles.gradeButton}
            />
            <PrimaryButton
              title="通过"
              compact
              loading={grading}
              onPress={() => void grade(true)}
              style={styles.gradeButton}
            />
          </View>
        ) : null}
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 12 },
    head: { flexDirection: 'row', alignItems: 'flex-start', gap: 10 },
    homeworkTitle: { flex: 1, fontSize: 16, fontWeight: '600', lineHeight: 23, color: tokens.colors.fg },
    time: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    photoGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    photo: {
      width: 96,
      height: 128,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    gradeRow: { flexDirection: 'row', gap: 10 },
    gradeButton: { flex: 1 },
    emptyText: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg3 },
  });
}
