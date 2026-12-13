/**
 * 周汇总学生详情：只统计读/背，其它作业查看本班作业页。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../../api/client';
import { teacherApi } from '../../../../../api/teacher';
import type { SummaryStudentDetail } from '../../../../../api/types';
import {
  Card,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  SectionHeader,
  StatusTag,
  type StatusTone,
} from '../../../../../components/base';
import { useTheme } from '../../../../../ui/theme';
import { formatWeekRange, summaryCellText } from '../../../../../utils/week';

function statusTone(status: number): StatusTone {
  if (status === 1) {
    return 'success';
  }
  if (status === 0) {
    return 'danger';
  }
  return 'neutral';
}

function statusLabel(status: number): string {
  if (status === 1) {
    return '完成';
  }
  if (status === 0) {
    return '未完成';
  }
  return '无任务';
}

export default function SummaryStudentScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; memberId: string }>();
  const summaryId = typeof params.id === 'string' ? params.id : '';
  const memberId = typeof params.memberId === 'string' ? params.memberId : '';
  const [detail, setDetail] = useState<SummaryStudentDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setError('');
    try {
      setDetail(await teacherApi.summaries.studentDetail(summaryId, memberId));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [memberId, summaryId]);

  useEffect(() => {
    void load();
  }, [load]);

  if (loading) {
    return <LoadingScreen text="正在加载学生详情…" />;
  }
  if (error || !detail) {
    return (
      <Page header={<NavBar title="学生详情" onBack={() => router.back()} />}>
        <ErrorState message={error || '学生详情加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  return (
    <Page
      header={
        <NavBar
          title={detail.displayName}
          subtitle={formatWeekRange(detail.weekStart, detail.weekEnd)}
          onBack={() => router.back()}
        />
      }
    >
      <Card padding={16} style={styles.overallCard}>
        <Text style={styles.overallLabel}>本周汇总</Text>
        <View style={styles.overallRow}>
          {[
            ['读', detail.readStatus],
            ['背', detail.reciteStatus],
          ].map(([label, status]) => (
            <View key={String(label)} style={styles.overallItem}>
              <Text style={[styles.overallValue, Number(status) === 1 && styles.pass, Number(status) === 0 && styles.fail]}>
                {summaryCellText(Number(status))}
              </Text>
              <Text style={styles.overallItemLabel}>{label}</Text>
            </View>
          ))}
        </View>
        <Text style={styles.hint}>周汇总只统计读/背；其它作业可在本班作业页查看和批改。</Text>
      </Card>

      <SectionHeader title="本周作业" />
      {detail.assignments.length === 0 ? (
        <Card padding={16}>
          <Text style={styles.hint}>本周没有需要统计的作业。</Text>
        </Card>
      ) : (
        <Card padding={2}>
          {detail.assignments.map((item) => (
            <View key={item.assignmentId} style={styles.row}>
              <View style={styles.main}>
                <Text style={styles.title} numberOfLines={1}>{item.title}</Text>
                <Text style={styles.meta}>
                  读 {item.readDone}/{item.readTotal} · 背 {item.reciteDone}/{item.reciteTotal}
                </Text>
              </View>
              <View style={styles.tags}>
                <StatusTag tone={statusTone(item.readStatus)}>读 {statusLabel(item.readStatus)}</StatusTag>
                <StatusTag tone={statusTone(item.reciteStatus)}>背 {statusLabel(item.reciteStatus)}</StatusTag>
              </View>
            </View>
          ))}
        </Card>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    overallCard: { gap: 10 },
    overallLabel: { fontSize: 12, color: tokens.colors.fg3 },
    overallRow: { flexDirection: 'row', gap: 10 },
    overallItem: {
      flex: 1,
      alignItems: 'center',
      paddingVertical: 12,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    overallValue: { fontSize: 22, fontWeight: '700', color: tokens.colors.fg3 },
    overallItemLabel: { fontSize: 11, color: tokens.colors.fg3, marginTop: 2 },
    pass: { color: tokens.colors.success },
    fail: { color: tokens.colors.danger },
    hint: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    row: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 12,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    main: { flex: 1, gap: 4 },
    title: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    meta: { fontSize: 11, color: tokens.colors.fg3 },
    tags: { flexDirection: 'row', gap: 6 },
  });
}
