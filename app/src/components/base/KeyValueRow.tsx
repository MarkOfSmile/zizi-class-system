/**
 * 键值行：左侧标签、右侧值，行间发丝线。
 */
import React, { useMemo } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useTheme } from '../../ui/theme';

export function KeyValueRow({
  label,
  value,
  first,
}: {
  label: string;
  value?: React.ReactNode;
  /** 首行不画顶部分割线 */
  first?: boolean;
}) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={[styles.row, first && styles.first]}>
      <Text style={styles.label}>{label}</Text>
      <Text style={styles.value} numberOfLines={2}>
        {value ?? '—'}
      </Text>
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    row: {
      minHeight: 44,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 12,
      paddingHorizontal: 14,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    first: { borderTopWidth: 0 },
    label: { fontSize: 13, color: tokens.colors.fg3 },
    value: {
      flexShrink: 1,
      fontSize: 13,
      fontWeight: '600',
      color: tokens.colors.fg,
      textAlign: 'right',
    },
  });
}
