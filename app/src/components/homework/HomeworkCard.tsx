/**
 * 学生作业卡：名称、截止时间与听/读/背/写四项状态。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { HomeworkSummary } from '../../api/types';
import { useTheme } from '../../ui/theme';
import { formatDateTime } from '../../utils/format';
import { taskStatusText, writingStatusText } from '../../utils/week';
import { Card } from '../base/Card';
import { StatusTag } from '../base/Tags';

export interface HomeworkCardProps {
  homework: HomeworkSummary;
  onPress: () => void;
}

function listenLabel(status: number, hasListen: boolean): string {
  if (!hasListen) {
    return '听 —';
  }
  if (status === 2) {
    return '听 ✓';
  }
  if (status === 1) {
    return '听 进行中';
  }
  return '听 未开始';
}

export function HomeworkCard({ homework, onPress }: HomeworkCardProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const submitted = homework.readStatus === 2 && homework.reciteStatus === 2;
  return (
    <Pressable onPress={onPress}>
      <Card padding={16} style={styles.card}>
        <View style={styles.head}>
          <Text style={styles.title} numberOfLines={1}>
            {homework.title}
          </Text>
          <StatusTag tone={submitted ? 'success' : 'pending'}>
            {submitted ? '读背已提交' : '待完成'}
          </StatusTag>
        </View>
        <Text style={styles.due}>截止 {formatDateTime(homework.dueAt)}</Text>
        <View style={styles.tags}>
          <StatusTag tone={homework.listenStatus === 2 ? 'success' : 'neutral'}>
            {listenLabel(homework.listenStatus, homework.hasListen)}
          </StatusTag>
          <StatusTag tone={homework.readStatus === 2 ? 'success' : 'neutral'}>
            读 {taskStatusText(homework.readStatus)}
          </StatusTag>
          <StatusTag tone={homework.reciteStatus === 2 ? 'success' : 'neutral'}>
            背 {taskStatusText(homework.reciteStatus)}
          </StatusTag>
          <StatusTag tone={homework.writeStatus === 2 ? 'success' : 'neutral'}>
            写 {writingStatusText(homework.writeStatus)}
          </StatusTag>
        </View>
      </Card>
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 8 },
    head: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    title: { flex: 1, fontSize: 15, fontWeight: '600', color: tokens.colors.fg },
    due: { fontSize: 11, color: tokens.colors.fg3 },
    tags: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
  });
}
