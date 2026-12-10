/**
 * 按钮：主按钮（accent）、次按钮（描边）、幽灵按钮、危险按钮。
 */
import React, { useMemo } from 'react';
import {
  ActivityIndicator,
  Pressable,
  StyleSheet,
  Text,
  type StyleProp,
  type ViewStyle,
} from 'react-native';
import { useTheme } from '../../ui/theme';

interface BaseButtonProps {
  title: string;
  onPress: () => void;
  disabled?: boolean;
  loading?: boolean;
  /** 通栏宽度 */
  block?: boolean;
  style?: StyleProp<ViewStyle>;
  /** 紧凑高度（表单行内按钮） */
  compact?: boolean;
}

export function PrimaryButton({
  title,
  onPress,
  disabled,
  loading,
  block,
  style,
  compact,
}: BaseButtonProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const inactive = disabled || loading;
  return (
    <Pressable
      onPress={onPress}
      disabled={inactive}
      accessibilityRole="button"
      style={({ pressed }) => [
        styles.base,
        styles.primary,
        compact && styles.compact,
        block && styles.block,
        inactive && styles.disabled,
        pressed && !inactive && styles.pressed,
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={tokens.colors.onAccent} size="small" />
      ) : (
        <Text style={[styles.text, styles.primaryText]} numberOfLines={1}>
          {title}
        </Text>
      )}
    </Pressable>
  );
}

export function SecondaryButton({
  title,
  onPress,
  disabled,
  loading,
  block,
  style,
  compact,
}: BaseButtonProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const inactive = disabled || loading;
  return (
    <Pressable
      onPress={onPress}
      disabled={inactive}
      accessibilityRole="button"
      style={({ pressed }) => [
        styles.base,
        styles.secondary,
        compact && styles.compact,
        block && styles.block,
        inactive && styles.disabled,
        pressed && !inactive && styles.pressed,
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={tokens.colors.fg} size="small" />
      ) : (
        <Text style={[styles.text, styles.secondaryText]} numberOfLines={1}>
          {title}
        </Text>
      )}
    </Pressable>
  );
}

export function GhostButton({
  title,
  onPress,
  disabled,
  loading,
  block,
  style,
  compact,
}: BaseButtonProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const inactive = disabled || loading;
  return (
    <Pressable
      onPress={onPress}
      disabled={inactive}
      accessibilityRole="button"
      style={({ pressed }) => [
        styles.base,
        styles.ghost,
        compact && styles.compact,
        block && styles.block,
        inactive && styles.disabled,
        pressed && !inactive && styles.pressed,
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={tokens.colors.fg2} size="small" />
      ) : (
        <Text style={[styles.text, styles.ghostText]} numberOfLines={1}>
          {title}
        </Text>
      )}
    </Pressable>
  );
}

export function DangerButton({
  title,
  onPress,
  disabled,
  loading,
  block,
  style,
  compact,
}: BaseButtonProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const inactive = disabled || loading;
  return (
    <Pressable
      onPress={onPress}
      disabled={inactive}
      accessibilityRole="button"
      style={({ pressed }) => [
        styles.base,
        styles.danger,
        compact && styles.compact,
        block && styles.block,
        inactive && styles.disabled,
        pressed && !inactive && styles.pressed,
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={tokens.colors.onAccent} size="small" />
      ) : (
        <Text style={[styles.text, styles.dangerText]} numberOfLines={1}>
          {title}
        </Text>
      )}
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    base: {
      minHeight: 44,
      paddingHorizontal: 22,
      borderRadius: tokens.radius.pill,
      alignItems: 'center',
      justifyContent: 'center',
    },
    compact: { minHeight: 34, paddingHorizontal: 14 },
    block: { alignSelf: 'stretch', width: '100%' },
    primary: { backgroundColor: tokens.colors.accent },
    secondary: {
      backgroundColor: tokens.colors.surface2,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
    },
    ghost: { backgroundColor: 'transparent' },
    danger: { backgroundColor: tokens.colors.danger },
    disabled: { opacity: 0.45 },
    pressed: { opacity: 0.82 },
    text: { fontSize: 14, fontWeight: '600' },
    primaryText: { color: tokens.colors.onAccent },
    secondaryText: { color: tokens.colors.fg },
    ghostText: { color: tokens.colors.fg2 },
    dangerText: { color: tokens.colors.onAccent },
  });
}
