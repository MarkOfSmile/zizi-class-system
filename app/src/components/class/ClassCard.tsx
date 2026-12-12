/**
 * 班级卡片：名称、人数、学生待完成数或老师最近汇总状态。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { ClassSummary } from '../../api/types';
import { useTheme } from '../../ui/theme';
import { Card } from '../base/Card';
import { StatusTag } from '../base/Tags';

export interface ClassCardProps {
  clazz: ClassSummary;
  mode: 'student' | 'teacher';
  onPress: () => void;
}

export function ClassCard({ clazz, mode, onPress }: ClassCardProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const pending = Number(clazz.pendingHomeworkCount || 0);
  return (
    <Pressable onPress={onPress}>
      <Card padding={16} style={styles.card}>
        <View style={styles.main}>
          <Text style={styles.name} numberOfLines={1}>
            {clazz.name}
          </Text>
          <Text style={styles.meta}>
            {mode === 'teacher' && clazz.owner === false ? '协作教师 · ' : ''}
            {clazz.memberCount} 人 · 已加入 {clazz.joinedCount}
          </Text>
        </View>
        {mode === 'student' ? (
          pending > 0 ? (
            <StatusTag tone="accent">{pending} 份待完成</StatusTag>
          ) : (
            <StatusTag tone="success">全部完成</StatusTag>
          )
        ) : clazz.latestSummaryStatus === 1 ? (
          <StatusTag tone="success">汇总已定稿</StatusTag>
        ) : clazz.latestSummaryStatus === 0 ? (
          <StatusTag tone="pending">汇总更新中</StatusTag>
        ) : (
          <StatusTag>暂无汇总</StatusTag>
        )}
        <Text style={styles.chev}>›</Text>
      </Card>
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { flexDirection: 'row', alignItems: 'center', gap: 10 },
    main: { flex: 1, gap: 4 },
    name: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg },
    meta: { fontSize: 11, color: tokens.colors.fg3 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
  });
}
