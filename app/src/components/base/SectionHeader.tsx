/**
 * 区块标题：标题 + 右侧「查看全部」或自定义操作。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View, type StyleProp, type ViewStyle } from 'react-native';
import { useTheme } from '../../ui/theme';

export interface SectionHeaderProps {
  title: string;
  actionLabel?: string;
  onAction?: () => void;
  rightNode?: React.ReactNode;
  style?: StyleProp<ViewStyle>;
}

export function SectionHeader({ title, actionLabel, onAction, rightNode, style }: SectionHeaderProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={[styles.row, style]}>
      <Text style={styles.title}>{title}</Text>
      {rightNode ?? (
        actionLabel ? (
          <Pressable onPress={onAction} hitSlop={8} style={styles.action} accessibilityRole="button">
            <Text style={styles.actionText}>{actionLabel}</Text>
            <Text style={styles.chev}>›</Text>
          </Pressable>
        ) : null
      )}
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    row: {
      minHeight: 28,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 12,
      marginTop: 2,
    },
    title: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg, letterSpacing: 0.2 },
    action: { flexDirection: 'row', alignItems: 'center', gap: 2, paddingLeft: 8, minHeight: 30 },
    actionText: { fontSize: 13, color: tokens.colors.fg2 },
    chev: { fontSize: 16, color: tokens.colors.fg3, marginTop: -1 },
  });
}
