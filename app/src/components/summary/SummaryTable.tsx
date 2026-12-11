/**
 * 周汇总表格：姓名、听/读/背、纠正内容。
 */
import React, { useMemo } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import type { SummaryRow } from '../../api/types';
import { useTheme } from '../../ui/theme';
import { correctionsText } from '../../utils/wordResult';
import { summaryCellText } from '../../utils/week';

export interface SummaryTableProps {
  rows: SummaryRow[];
  onPressRow: (row: SummaryRow) => void;
}

function cellTone(status: number) {
  if (status === 1) {
    return 'pass';
  }
  if (status === 0) {
    return 'fail';
  }
  return 'none';
}

export function SummaryTable({ rows, onPressRow }: SummaryTableProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.table}>
      <View style={[styles.row, styles.head]}>
        <Text style={[styles.name, styles.headText]}>学生</Text>
        <Text style={[styles.status, styles.headText]}>听</Text>
        <Text style={[styles.status, styles.headText]}>读</Text>
        <Text style={[styles.status, styles.headText]}>背</Text>
        <Text style={[styles.corrections, styles.headText]}>纠正</Text>
      </View>
      {rows.map((row) => (
        <Pressable
          key={row.memberId}
          onPress={() => onPressRow(row)}
          style={({ pressed }) => [styles.row, styles.bodyRow, pressed && styles.pressed]}
        >
          <Text style={styles.name} numberOfLines={1}>
            {row.displayName}
          </Text>
          {[row.listenStatus, row.readStatus, row.reciteStatus].map((status, index) => (
            <Text
              key={`${row.memberId}-${index}`}
              style={[
                styles.status,
                styles.cell,
                cellTone(status) === 'pass' && styles.pass,
                cellTone(status) === 'fail' && styles.fail,
              ]}
            >
              {summaryCellText(status)}
            </Text>
          ))}
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.correctionWrap}>
            <Text style={styles.correction} numberOfLines={2}>
              {correctionsText(row.corrections) || '—'}
            </Text>
          </ScrollView>
        </Pressable>
      ))}
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    table: {
      borderRadius: tokens.radius.item,
      overflow: 'hidden',
      backgroundColor: tokens.colors.surface,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.line,
    },
    row: { flexDirection: 'row', alignItems: 'center', paddingHorizontal: 10 },
    head: { minHeight: 34, backgroundColor: tokens.colors.surface2 },
    bodyRow: { minHeight: 48, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: tokens.colors.line },
    pressed: { backgroundColor: tokens.colors.surface2 },
    headText: { fontSize: 11, fontWeight: '600', color: tokens.colors.fg3 },
    name: { flex: 1.2, fontSize: 13, fontWeight: '600', color: tokens.colors.fg },
    status: { width: 34, textAlign: 'center' },
    cell: { fontSize: 16, fontWeight: '700' },
    pass: { color: tokens.colors.success },
    fail: { color: tokens.colors.danger },
    corrections: { flex: 2.6, fontSize: 11, color: tokens.colors.fg2 },
    correctionWrap: { flex: 2.6, maxHeight: 40 },
    correction: { fontSize: 11, lineHeight: 18, color: tokens.colors.fg2 },
  });
}
