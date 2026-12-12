/**
 * 周汇总分享卡：固定浅色导出，包含班级/周/课文/听读背/纠正/图例。
 */
import React, { forwardRef, useMemo } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import type { SummaryRow, WeeklySummary } from '../../api/types';
import type { ViewRef } from '../../media';
import { formatWeekRange, summaryCellText } from '../../utils/week';
import { correctionsText } from '../../utils/wordResult';

export interface SummaryShareCardProps {
  summary: WeeklySummary;
}

const CARD_WIDTH = 360;

function statusColor(status: number) {
  if (status === 1) {
    return '#187A3E';
  }
  if (status === 0) {
    return '#C4342B';
  }
  return '#928E88';
}

export const SummaryShareCard = forwardRef<ViewRef, SummaryShareCardProps>(function SummaryShareCard(
  { summary },
  ref,
) {
  const styles = useMemo(() => createStyles(), []);
  return (
    <View ref={ref} collapsable={false} style={styles.card}>
      <Text style={styles.brand}>zizi英语 · 朗读作业周汇总</Text>
      <Text style={styles.title}>{summary.className}</Text>
      <Text style={styles.week}>{formatWeekRange(summary.weekStart, summary.weekEnd)}</Text>
      <Text style={styles.status}>{summary.status === 1 ? '已定稿' : '更新中'}</Text>

      <View style={styles.lessonBox}>
        <Text style={styles.lessonLabel}>本周课文</Text>
        <Text style={styles.lessonNames}>
          {summary.lessonNames.length ? summary.lessonNames.join('、') : '—'}
        </Text>
      </View>

      <View style={styles.tableHead}>
        <Text style={[styles.name, styles.headText]}>学生</Text>
        <Text style={[styles.cell, styles.headText]}>听</Text>
        <Text style={[styles.cell, styles.headText]}>读</Text>
        <Text style={[styles.cell, styles.headText]}>背</Text>
        <Text style={[styles.correction, styles.headText]}>纠正</Text>
      </View>
      {summary.rows.map((row: SummaryRow) => (
        <View key={row.memberId} style={styles.tableRow}>
          <Text style={styles.name}>{row.displayName}</Text>
          {[row.listenStatus, row.readStatus, row.reciteStatus].map((status, index) => (
            <Text key={`${row.memberId}-${index}`} style={[styles.cell, { color: statusColor(status) }]}>
              {summaryCellText(status)}
            </Text>
          ))}
          <Text style={styles.correction}>{correctionsText(row.corrections) || '—'}</Text>
        </View>
      ))}

      <View style={styles.legend}>
        <Text style={styles.legendText}>✓ 全部达标</Text>
        <Text style={styles.legendText}>× 有未完成或问题词</Text>
        <Text style={styles.legendText}>— 无该项作业</Text>
      </View>
      <Text style={styles.footer}>生成时间 {summary.updatedAt?.replace('T', ' ').slice(0, 16)}</Text>
    </View>
  );
});

function createStyles() {
  return StyleSheet.create({
    card: {
      width: CARD_WIDTH,
      backgroundColor: '#FFFFFF',
      paddingHorizontal: 18,
      paddingVertical: 18,
    },
    brand: { fontSize: 10, color: '#928E88', letterSpacing: 0.4 },
    title: { marginTop: 6, fontSize: 22, fontWeight: '700', color: '#211E1B' },
    week: { marginTop: 2, fontSize: 13, color: '#57524C' },
    status: { marginTop: 2, fontSize: 11, color: '#C43E0A' },
    lessonBox: {
      marginTop: 12,
      padding: 10,
      borderRadius: 10,
      backgroundColor: '#F6F5F1',
      gap: 3,
    },
    lessonLabel: { fontSize: 10, color: '#736D65' },
    lessonNames: { fontSize: 12, lineHeight: 19, color: '#211E1B' },
    tableHead: {
      marginTop: 12,
      flexDirection: 'row',
      alignItems: 'center',
      paddingVertical: 6,
      borderBottomWidth: StyleSheet.hairlineWidth,
      borderBottomColor: 'rgba(33,30,27,.16)',
    },
    tableRow: {
      flexDirection: 'row',
      alignItems: 'center',
      paddingVertical: 7,
      borderBottomWidth: StyleSheet.hairlineWidth,
      borderBottomColor: 'rgba(33,30,27,.08)',
    },
    headText: { fontSize: 10, color: '#736D65', fontWeight: '600' },
    name: { flex: 1.1, fontSize: 12, fontWeight: '600', color: '#211E1B' },
    cell: { width: 26, textAlign: 'center', fontSize: 14, fontWeight: '700' },
    correction: { flex: 2.1, fontSize: 10, lineHeight: 16, color: '#57524C' },
    legend: { marginTop: 12, gap: 2 },
    legendText: { fontSize: 9.5, color: '#736D65' },
    footer: { marginTop: 10, fontSize: 9, color: '#928E88' },
  });
}
