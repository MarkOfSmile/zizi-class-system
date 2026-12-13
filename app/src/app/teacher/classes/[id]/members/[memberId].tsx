/**
 * 教师查看单个学生的本班作业状态，并可进入某次作业的报告与批改。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../../api/client';
import { teacherApi } from '../../../../../api/teacher';
import type { ClassMember, MemberAssignmentStatus } from '../../../../../api/types';
import {
  Card,
  ErrorState,
  NavBar,
  Page,
  SectionHeader,
  StatusTag,
  type StatusTone,
} from '../../../../../components/base';
import { useTheme } from '../../../../../ui/theme';
import { formatDateTime } from '../../../../../utils/format';

function otherLabel(status: number): { label: string; tone: StatusTone } {
  if (status === 2) {
    return { label: '其它已通过', tone: 'success' };
  }
  if (status === 3) {
    return { label: '其它未通过', tone: 'danger' };
  }
  if (status === 1) {
    return { label: '其它待批改', tone: 'pending' };
  }
  return { label: '其它未提交', tone: 'neutral' };
}

export default function TeacherMemberAssignmentsScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; memberId: string }>();
  const classId = typeof params.id === 'string' ? params.id : '';
  const memberId = typeof params.memberId === 'string' ? params.memberId : '';
  const [member, setMember] = useState<ClassMember | null>(null);
  const [items, setItems] = useState<MemberAssignmentStatus[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [detail, assignments] = await Promise.all([
        teacherApi.classes.detail(classId),
        teacherApi.assignments.memberAssignments(classId, memberId),
      ]);
      setMember(detail.members.find((item) => item.id === memberId) ?? null);
      setItems(assignments);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [classId, memberId]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  if (loading) {
    return (
      <Page header={<NavBar title="学生作业" onBack={() => router.back()} />}>
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      </Page>
    );
  }
  if (error) {
    return (
      <Page header={<NavBar title="学生作业" onBack={() => router.back()} />}>
        <ErrorState message={error} onRetry={() => void load()} />
      </Page>
    );
  }

  return (
    <Page
      header={
        <NavBar
          title={member?.displayName ?? '学生作业'}
          subtitle={member?.joined ? '已加入班级' : '待加入'}
          onBack={() => router.back()}
          rightText="刷新"
          onRight={() => void load()}
        />
      }
    >
      <SectionHeader title="本班作业" />
      {items.length === 0 ? (
        <Card padding={16}>
          <Text style={styles.hint}>还没有该学生可见的作业。</Text>
        </Card>
      ) : (
        <Card padding={2}>
          {items.map((item) => {
            const other = otherLabel(item.otherStatus);
            return (
              <Pressable
                key={item.assignmentId}
                onPress={() => {
                  if (!member?.userId) {
                    return;
                  }
                  router.push(
                    `/teacher/classes/${classId}/assignments/${item.assignmentId}/students/${member.userId}`,
                  );
                }}
                style={({ pressed }) => [styles.row, pressed && styles.rowPressed]}
              >
                <View style={styles.main}>
                  <View style={styles.head}>
                    <Text style={styles.title} numberOfLines={1}>{item.title}</Text>
                    {item.pending ? <StatusTag tone="pending">待完成</StatusTag> : <StatusTag tone="success">已完成</StatusTag>}
                  </View>
                  <Text style={styles.meta}>
                    读 {item.readSectionDone}/{item.readSectionTotal} · 背 {item.reciteSectionDone}/{item.reciteSectionTotal}
                  </Text>
                  <Text style={styles.hint}>发布 {formatDateTime(item.publishedAt)} · 截止 {formatDateTime(item.dueAt)}</Text>
                  <StatusTag tone={other.tone}>{other.label}</StatusTag>
                </View>
                <Text style={styles.chev}>›</Text>
              </Pressable>
            );
          })}
        </Card>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', minHeight: 160 },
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
    rowPressed: { backgroundColor: tokens.colors.surface2 },
    main: { flex: 1, gap: 4 },
    head: { flexDirection: 'row', alignItems: 'center', gap: 6, flexWrap: 'wrap' },
    title: { flex: 1, fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    meta: { fontSize: 12, color: tokens.colors.fg2 },
    chev: { fontSize: 20, color: tokens.colors.fg3 },
  });
}
