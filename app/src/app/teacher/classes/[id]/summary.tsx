/**
 * 老师周汇总：周切换、汇总状态、学生表格与导出入口。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, ScrollView, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../api/client';
import { teacherApi } from '../../../../api/teacher';
import type { WeeklySummary } from '../../../../api/types';
import {
  Card,
  Chip,
  EmptyState,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SectionHeader,
  StatusTag,
} from '../../../../components/base';
import { SummaryTable } from '../../../../components/summary/SummaryTable';
import { useToast } from '../../../../ui/feedback';
import { useTheme } from '../../../../ui/theme';
import { formatWeekRange, summaryStatusText } from '../../../../utils/week';

export default function TeacherSummaryScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const classId = typeof params.id === 'string' ? params.id : '';
  const [className, setClassName] = useState('周汇总');
  const [summaries, setSummaries] = useState<WeeklySummary[]>([]);
  const [selectedId, setSelectedId] = useState<string>('');
  const [detail, setDetail] = useState<WeeklySummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState('');

  const loadDetail = useCallback(async (summaryId: string) => {
    setDetailLoading(true);
    try {
      setDetail(await teacherApi.summaries.detail(summaryId));
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setDetailLoading(false);
    }
  }, [toast]);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [classDetail, page] = await Promise.all([
        teacherApi.classes.detail(classId),
        teacherApi.summaries.list(classId, 1, 20),
      ]);
      setClassName(classDetail.name);
      setSummaries(page.records);
      if (page.records.length > 0) {
        const nextId = selectedId && page.records.some((item) => item.id === selectedId)
          ? selectedId
          : page.records[0].id;
        setSelectedId(nextId);
        await loadDetail(nextId);
      } else {
        setSelectedId('');
        setDetail(null);
      }
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [classId, loadDetail, selectedId]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  const selectSummary = (id: string) => {
    setSelectedId(id);
    void loadDetail(id);
  };

  if (loading) {
    return <LoadingScreen text="正在加载周汇总…" />;
  }

  if (error) {
    return (
      <Page header={<NavBar title="周汇总" onBack={() => router.back()} />}>
        <ErrorState message={error} onRetry={() => void load()} />
      </Page>
    );
  }

  if (summaries.length === 0) {
    return (
      <Page header={<NavBar title="周汇总" subtitle={className} onBack={() => router.back()} />}>
        <EmptyState
          title="上周无作业"
          description="次周三会自动生成上一自然周的班级汇总，老师有作业后这里会显示表格。"
          actionLabel="返回班级"
          onAction={() => router.back()}
          icon="script"
        />
      </Page>
    );
  }

  return (
    <Page
      header={<NavBar title="周汇总" subtitle={className} onBack={() => router.back()} />}
      footer={
        detail ? (
          <View style={styles.footer}>
            <PrimaryButton
              title="生成图片"
              onPress={() => router.push(`/teacher/summaries/${detail.id}/export`)}
              block
            />
          </View>
        ) : null
      }
    >
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.weeks}>
        {summaries.map((summary, index) => (
          <Chip
            key={summary.id}
            label={`${index === 0 ? '最近 · ' : ''}${formatWeekRange(summary.weekStart, summary.weekEnd)}`}
            active={summary.id === selectedId}
            onPress={() => selectSummary(summary.id)}
          />
        ))}
      </ScrollView>

      {detailLoading || !detail ? (
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      ) : (
        <>
          <Card padding={16} style={styles.headCard}>
            <View style={styles.headRow}>
              <Text style={styles.weekText}>{formatWeekRange(detail.weekStart, detail.weekEnd)}</Text>
              <StatusTag tone={detail.status === 1 ? 'success' : 'pending'}>
                {summaryStatusText(detail.status)}
              </StatusTag>
            </View>
            <Text style={styles.lessonLabel}>本周课文</Text>
            <Text style={styles.lessonNames}>
              {detail.lessonNames.length ? detail.lessonNames.join('、') : '—'}
            </Text>
            <Text style={styles.meta}>更新于 {detail.updatedAt?.replace('T', ' ').slice(0, 16)}</Text>
          </Card>

          <SectionHeader title={`学生情况（${detail.rows.length} 人）`} />
          <SummaryTable
            rows={detail.rows}
            onPressRow={(row) =>
              router.push(`/teacher/summaries/${detail.id}/student/${row.memberId}`)
            }
          />
          <Text style={styles.legend}>✓ 全部达标 · × 有未完成或问题词 · — 无该项作业</Text>
        </>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    weeks: { gap: 8, paddingVertical: 2 },
    center: { alignItems: 'center', paddingVertical: 40 },
    headCard: { gap: 6 },
    headRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
    weekText: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg },
    lessonLabel: { marginTop: 4, fontSize: 11, color: tokens.colors.fg3 },
    lessonNames: { fontSize: 13, lineHeight: 20, color: tokens.colors.fg },
    meta: { fontSize: 10.5, color: tokens.colors.fg3 },
    legend: { marginTop: 8, fontSize: 10.5, color: tokens.colors.fg3 },
    footer: {
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
  });
}
