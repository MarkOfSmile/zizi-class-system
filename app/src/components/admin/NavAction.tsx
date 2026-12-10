/**
 * 导航栏右侧文字操作：统一强调色、点击区域与自动化标识。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text } from 'react-native';
import { useTheme } from '../../ui/theme';

export interface NavActionProps {
  label: string;
  onPress: () => void;
  testID?: string;
  accessibilityLabel?: string;
  disabled?: boolean;
}

export function NavAction({
  label,
  onPress,
  testID,
  accessibilityLabel,
  disabled,
}: NavActionProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <Pressable
      onPress={onPress}
      disabled={disabled}
      testID={testID}
      hitSlop={12}
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel ?? label}
      accessibilityState={{ disabled: Boolean(disabled) }}
      style={[styles.action, disabled && styles.disabled]}
    >
      <Text style={styles.text}>{label}</Text>
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    action: {
      minHeight: 44,
      minWidth: 44,
      alignItems: 'flex-end',
      justifyContent: 'center',
    },
    disabled: { opacity: 0.45 },
    text: { fontSize: 13, fontWeight: '600', color: tokens.colors.accent },
  });
}
