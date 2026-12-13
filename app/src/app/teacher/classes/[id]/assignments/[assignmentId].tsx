/**
 * 单次作业查看：本班学生状态、其它作业报表与进入学生报告/批改。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../../api/client';
import { teacherApi } from '../../../../../api/teacher';
import type {
  AssignmentStudentList,
  OtherReport,
} from '../../../../../api/types';
import {
  Card,
  Chip,
  ErrorState,
  NavBar,
  Page,
  SectionHeader,
  StatusTag,
  type StatusTone,
} from '../../../../../components/base';
import { useTheme } from '../../../../../ui/theme';
import { formatDateTime } from '../../../../../utils/format';

function otherTone(status: number): StatusTone {
  if (status === 2) {
    return 'success';
  }
  if (status === 3) {
    return 'danger';
  }
  if (status === 1) {
    return 'pending';
  }
  return 'neutral';
}

function otherLabel(status: number): string {
  if (status === 2) {
    return '已通过';
  }
  if (status === 3) {
    return '未通过';
  }
  if (status === 1) {
    return '待批改';
  }
  return '未提交';
}

export default function TeacherAssignmentStudentsScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; assignmentId: string }>();
  const classId = typeof params.id === 'string' ? params.id : '';
  const assignmentId = typeof params.assignmentId === 'string' ? params.assignmentId : '';
  const [data, setData] = useState<AssignmentStudentList | null>(null);
  const [report, setReport] = useState<OtherReport | null>(null);
  const [tag, setTag] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [students, otherReport] = await Promise.all([
        teacherApi.assignments.students(classId, assignmentId),
        teacherApi.assignments.otherReport(classId, assignmentId, tag ? [tag] : undefined),
      ]);
      setData(students);
      setReport(otherReport);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [assignmentId, classId, tag]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  if (loading && !data) {
    return (
      <Page header={<NavBar title="作业查看" onBack={() => router.back()} />}>
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      </Page>
    );
  }

  if (error || !data) {
    return (
      <Page header={<NavBar title="作业查看" onBack={() => router.back()} />}>
        <ErrorState message={error || '作业加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  return (
    <Page
      header={
        <NavBar
          title={data.title}
          subtitle={`${data.className} · 读线 ${data.readScoreLine} / ${data.readValidCount} 次 · 背线 ${data.reciteScoreLine}`}
          onBack={() => router.back()}
        />
      }
    >
      <Card padding={14} style={styles.summaryCard}>
        <View style={styles.summaryRow}>
          <View style={styles.summaryItem}>
            <Text style={styles.summaryValue}>{data.students.length}</Text>
            <Text style={styles.summaryLabel}>已加入学生</Text>
          </View>
          <View style={styles.summaryItem}>
            <Text style={styles.summaryValue}>
              {data.students.filter((item) => item.readSectionTotal > 0 && item.readSectionDone >= item.readSectionTotal).length}
            </Text>
            <Text style={styles.summaryLabel}>读全部完成</Text>
          </View>
          <View style={styles.summaryItem}>
            <Text style={styles.summaryValue}>
              {data.students.filter((item) => item.reciteSectionTotal > 0 && item.reciteSectionDone >= item.reciteSectionTotal).length}
            </Text>
            <Text style={styles.summaryLabel}>背全部达标</Text>
          </View>
        </View>
        <Text style={styles.hint}>点学生查看读/背报告、改总分和其它作业批改。</Text>
      </Card>

      <SectionHeader title="其它作业报表" />
      <Card padding={14} style={styles.reportCard}>
        <View style={styles.chipWrap}>
          <Chip label="全部" active={tag == null} onPress={() => setTag(null)} />
          {data.tags.map((item) => (
            <Chip key={item} label={item} active={tag === item} onPress={() => setTag(item)} />
          ))}
        </View>
        {report ? (
          <View style={styles.stats}>
            <View style={styles.stat}>
              <Text style={styles.statValue}>{report.submittedCount}/{report.studentCount}</Text>
              <Text style={styles.statLabel}>已提交</Text>
            </View>
            <View style={styles.stat}>
              <Text style={styles.statValue}>{report.passedCount}</Text>
              <Text style={styles.statLabel}>通过</Text>
            </View>
            <View style={styles.stat}>
              <Text style={styles.statValue}>{report.failedCount}</Text>
              <Text style={styles.statLabel}>不通过</Text>
            </View>
            <View style={styles.stat}>
              <Text style={styles.statValue}>{report.ungradedCount}</Text>
              <Text style={styles.statLabel}>未批改</Text>
            </View>
            <View style={styles.stat}>
              <Text style={styles.statValue}>{report.averageScore ?? '—'}</Text>
              <Text style={styles.statLabel}>平均分</Text>
            </View>
          </View>
        ) : null}
      </Card>

      <SectionHeader title="学生名单" />
      <Card padding={2}>
        {data.students.length === 0 ? (
          <Text style={[styles.hint, styles.empty]}>还没有已加入的学生。</Text>
        ) : (
          data.students.map((student) => (
            <Pressable
              key={student.userId}
              onPress={() => router.push(`/teacher/classes/${classId}/assignments/${assignmentId}/students/${student.userId}`)}
              style={({ pressed }) => [styles.row, pressed && styles.rowPressed]}
            >
              <View style={styles.rowMain}>
                <View style={styles.rowHead}>
                  <Text style={styles.name} numberOfLines={1}>{student.displayName}</Text>
                  {student.pending ? <StatusTag tone="pending">待完成</StatusTag> : <StatusTag tone="success">已完成</StatusTag>}
                  <StatusTag tone={otherTone(student.otherStatus)}>{otherLabel(student.otherStatus)}</StatusTag>
                </View>
                <Text style={styles.meta}>
                  读 {student.readSectionDone}/{student.readSectionTotal} · 背 {student.reciteSectionDone}/{student.reciteSectionTotal}
                  {student.manualScore != null ? ` · 人工分 ${student.manualScore}` : ''}
                </Text>
              </View>
              <Text style={styles.chev}>›</Text>
            </Pressable>
          ))
        )}
      </Card>
      <Text style={styles.footerHint}>数据更新于 {formatDateTime(new Date().toISOString())}</Text>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', minHeight: 160 },
    summaryCard: { gap: 10 },
    summaryRow: { flexDirection: 'row', gap: 10 },
    summaryItem: {
      flex: 1,
      alignItems: 'center',
      paddingVertical: 10,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    summaryValue: { fontSize: 20, fontWeight: '700', color: tokens.colors.fg },
    summaryLabel: { fontSize: 11, color: tokens.colors.fg3, marginTop: 2 },
    hint: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    reportCard: { gap: 12 },
    chipWrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    stats: { flexDirection: 'row', gap: 6 },
    stat: { flex: 1, alignItems: 'center', paddingVertical: 8, borderRadius: tokens.radius.thumb, backgroundColor: tokens.colors.surface2 },
    statValue: { fontSize: 16, fontWeight: '700', color: tokens.colors.fg },
    statLabel: { fontSize: 10, color: tokens.colors.fg3, marginTop: 2 },
    row: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    rowPressed: { backgroundColor: tokens.colors.surface2 },
    rowMain: { flex: 1, gap: 4 },
    rowHead: { flexDirection: 'row', alignItems: 'center', gap: 6, flexWrap: 'wrap' },
    name: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    meta: { fontSize: 11, color: tokens.colors.fg3 },
    chev: { fontSize: 20, color: tokens.colors.fg3 },
    empty: { padding: 16 },
    footerHint: { fontSize: 10, color: tokens.colors.fg3, textAlign: 'center', paddingVertical: 10 },
  });
}
