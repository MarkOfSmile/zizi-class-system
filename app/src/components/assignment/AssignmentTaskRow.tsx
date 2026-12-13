/**
 * 作业任务行：一个读/背板块或一次其它作业，学生首页与作业 Tab 共用。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { AssignmentOverviewItem, AssignmentOverviewTask } from '../../api/types';
import { iconToneColors, type IconTone } from '../../ui/iconTones';
import { useTheme } from '../../ui/theme';
import { formatDateTime } from '../../utils/format';
import { StatusTag, type StatusTone } from '../base/Tags';

export interface AssignmentTaskRowProps {
  item: AssignmentOverviewItem;
  task: AssignmentOverviewTask;
  onPress: () => void;
}

interface TaskTypeMeta {
  badge: string;
  title: string;
  action: string;
  tone: IconTone;
}

const TYPE_META: Record<AssignmentOverviewTask['type'], TaskTypeMeta> = {
  READ: { badge: '读', title: '朗读', action: '进朗读', tone: 'accent' },
  RECITE: { badge: '背', title: '背诵', action: '进背诵', tone: 'green' },
  OTHER: { badge: '其', title: '其它作业', action: '去提交', tone: 'slate' },
};

/** 任务状态文案与色调。 */
function taskStatus(task: AssignmentOverviewTask): { label: string; tone: StatusTone } {
  if (task.type === 'READ') {
    return task.completed === true
      ? { label: '已完成', tone: 'success' }
      : { label: '进行中', tone: 'pending' };
  }
  if (task.type === 'RECITE') {
    return task.completed === true
      ? { label: '已达标', tone: 'success' }
      : { label: '未达标', tone: 'danger' };
  }
  switch (task.otherStatus) {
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

/** 板块位置：第 N 页 X 块。 */
function sectionPosition(task: AssignmentOverviewTask): string {
  const parts: string[] = [];
  if (task.pageNo !== null) {
    parts.push(`第${task.pageNo}页`);
  }
  const section = task.sectionCode
    ? `${task.sectionCode}块`
    : task.sectionTitle ?? '';
  if (section) {
    parts.push(section);
  }
  return parts.join(' ');
}

/** 任务副标题：位置 + 进度/说明。 */
function taskDetail(item: AssignmentOverviewItem, task: AssignmentOverviewTask): string {
  if (task.type === 'OTHER') {
    const description = task.description?.trim() || '按老师要求完成';
    const base = `其它作业 · ${description}`;
    return task.manualScore !== null ? `${base} · 人工分 ${task.manualScore}` : base;
  }
  const position = sectionPosition(task);
  const prefix = position ? `${position} · ` : '';
  if (task.type === 'READ') {
    return `${prefix}分数线 ${item.readScoreLine} · 有效 ${task.readValidCount ?? 0}/${task.readRequiredCount ?? 0}`;
  }
  return `${prefix}分数线 ${item.reciteScoreLine} · ${task.completed === true ? '已达标' : '未达标'}`;
}

/** 任务标题：Unit / Lesson + 任务类型。 */
function taskTitle(item: AssignmentOverviewItem, task: AssignmentOverviewTask): string {
  if (task.type === 'OTHER') {
    return '其它作业';
  }
  const lesson = [item.unitName, item.lessonTitle].filter(Boolean).join(' ');
  return `${lesson} · ${TYPE_META[task.type].title}`;
}

/** 任务对应的学生页面：读/背直达跟读页，其它进提交页。 */
export function assignmentTaskRoute(
  item: AssignmentOverviewItem,
  task: AssignmentOverviewTask,
): string {
  if (task.type === 'OTHER') {
    return `/homeworks/${item.assignmentId}/other`;
  }
  const mode = task.type === 'READ' ? 'read' : 'recite';
  const sectionId = task.sectionId ? `&sectionId=${encodeURIComponent(task.sectionId)}` : '';
  return `/homeworks/${item.assignmentId}?mode=${mode}${sectionId}`;
}

export function AssignmentTaskRow({ item, task, onPress }: AssignmentTaskRowProps) {
  const { tokens, themeName } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const meta = TYPE_META[task.type];
  const tone = iconToneColors(meta.tone, themeName);
  const status = taskStatus(task);
  const metaParts = [item.className];
  if (item.dueAt) {
    metaParts.push(`截止 ${formatDateTime(item.dueAt)}`);
  }

  return (
    <Pressable
      onPress={onPress}
      accessibilityRole="button"
      style={({ pressed }) => [styles.row, pressed && styles.rowPressed]}
    >
      <View style={[styles.badge, { backgroundColor: tone.soft }]}>
        <Text style={[styles.badgeText, { color: tone.color }]}>{meta.badge}</Text>
      </View>
      <View style={styles.main}>
        <Text style={styles.title} numberOfLines={1}>
          {taskTitle(item, task)}
        </Text>
        <Text style={styles.sub} numberOfLines={2}>
          {taskDetail(item, task)}
        </Text>
        <Text style={styles.meta} numberOfLines={1}>
          {metaParts.join(' · ')}
        </Text>
      </View>
      <View style={styles.right}>
        <StatusTag tone={status.tone}>{status.label}</StatusTag>
        <Text style={styles.go}>{meta.action} ›</Text>
      </View>
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    row: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 12,
    },
    rowPressed: { backgroundColor: tokens.colors.surface2 },
    badge: {
      width: 30,
      height: 30,
      borderRadius: 9,
      flexShrink: 0,
      alignItems: 'center',
      justifyContent: 'center',
    },
    badgeText: { fontSize: 12, fontWeight: '600' },
    main: { flex: 1, minWidth: 0, gap: 2 },
    title: { fontSize: 13, fontWeight: '600', lineHeight: 18, color: tokens.colors.fg },
    sub: { fontSize: 11, lineHeight: 16, color: tokens.colors.fg3 },
    meta: { fontSize: 10, lineHeight: 14, color: tokens.colors.fg3 },
    right: { flexShrink: 0, alignItems: 'flex-end', gap: 6 },
    go: { fontSize: 10, color: tokens.colors.accent },
  });
}
