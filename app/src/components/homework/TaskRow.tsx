/**
 * 作业详情任务行。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useTheme } from '../../ui/theme';
import { StatusTag } from '../base/Tags';

export interface TaskRowProps {
  title: string;
  subtitle?: string;
  statusText: string;
  tone?: 'neutral' | 'success' | 'pending' | 'danger';
  disabled?: boolean;
  onPress?: () => void;
}

export function TaskRow({ title, subtitle, statusText, tone = 'neutral', disabled, onPress }: TaskRowProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <Pressable
      onPress={onPress}
      disabled={disabled || !onPress}
      style={({ pressed }) => [styles.row, pressed && onPress && styles.pressed, disabled && styles.disabled]}
    >
      <View style={styles.main}>
        <Text style={styles.title}>{title}</Text>
        {subtitle ? <Text style={styles.subtitle}>{subtitle}</Text> : null}
      </View>
      <StatusTag tone={tone}>{statusText}</StatusTag>
      {onPress ? <Text style={styles.chev}>›</Text> : null}
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    row: {
      minHeight: 58,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    pressed: { backgroundColor: tokens.colors.surface2 },
    disabled: { opacity: 0.55 },
    main: { flex: 1, gap: 3 },
    title: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    subtitle: { fontSize: 11, color: tokens.colors.fg3 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
  });
}
