/**
 * 标签族：筛选 Chip、普通 Tag 与状态 StatusTag。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View, type StyleProp, type ViewStyle } from 'react-native';
import { useTheme } from '../../ui/theme';

export interface ChipProps {
  label: string;
  active?: boolean;
  onPress?: () => void;
  /** 右侧数量 */
  count?: number;
  /** 前置图标文案 */
  icon?: string;
  style?: StyleProp<ViewStyle>;
}

export function Chip({ label, active, onPress, count, icon, style }: ChipProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <Pressable
      onPress={onPress}
      disabled={!onPress}
      accessibilityRole={onPress ? 'button' : undefined}
      accessibilityState={{ selected: Boolean(active) }}
      style={[styles.chip, active && styles.chipActive, style]}
    >
      {icon ? (
        <Text style={[styles.chipIcon, active && styles.chipTextActive]}>{icon}</Text>
      ) : null}
      <Text style={[styles.chipText, active && styles.chipTextActive]} numberOfLines={1}>
        {label}
      </Text>
      {count !== undefined ? (
        <Text style={[styles.chipCount, active && styles.chipTextActive]}>{count}</Text>
      ) : null}
    </Pressable>
  );
}

export type StatusTone = 'neutral' | 'success' | 'pending' | 'danger' | 'accent' | 'solid';

export interface StatusTagProps {
  children: React.ReactNode;
  tone?: StatusTone;
  style?: StyleProp<ViewStyle>;
}

export function StatusTag({ children, tone = 'neutral', style }: StatusTagProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const toneStyle =
    tone === 'success'
      ? styles.toneSuccess
      : tone === 'pending'
        ? styles.tonePending
        : tone === 'danger'
          ? styles.toneDanger
          : tone === 'accent'
            ? styles.toneAccent
            : tone === 'solid'
              ? styles.toneSolid
              : null;
  const textStyle =
    tone === 'success'
      ? styles.textSuccess
      : tone === 'pending'
        ? styles.textPending
        : tone === 'danger'
          ? styles.textDanger
          : tone === 'accent'
            ? styles.textAccent
            : tone === 'solid'
              ? styles.textSolid
              : null;
  return (
    <View style={[styles.status, toneStyle, style]}>
      <Text style={[styles.statusText, textStyle]} numberOfLines={1}>
        {children}
      </Text>
    </View>
  );
}

export interface TagProps {
  children: React.ReactNode;
  tone?: 'neutral' | 'accent';
  style?: StyleProp<ViewStyle>;
}

/** 行业、角色等轻量标签（与 StatusTag 区分：透明底 + 描边）。 */
export function Tag({ children, tone = 'neutral', style }: TagProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={[styles.tag, tone === 'accent' && styles.tagAccent, style]}>
      <Text style={[styles.tagText, tone === 'accent' && styles.tagTextAccent]} numberOfLines={1}>
        {children}
      </Text>
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    chip: {
      minHeight: 34,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 4,
      paddingHorizontal: 12,
      borderRadius: tokens.radius.pill,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
      backgroundColor: tokens.colors.surface,
    },
    chipActive: { backgroundColor: tokens.colors.fg, borderColor: tokens.colors.fg },
    chipIcon: { fontSize: 13, color: tokens.colors.fg3 },
    chipText: { fontSize: 13, color: tokens.colors.fg2 },
    chipTextActive: { color: tokens.colors.bg, fontWeight: '600' },
    chipCount: { fontSize: 11, color: tokens.colors.fg3, opacity: 0.8 },
    status: {
      minHeight: 22,
      paddingHorizontal: 8,
      borderRadius: 6,
      alignItems: 'center',
      justifyContent: 'center',
      alignSelf: 'flex-start',
    },
    statusText: { fontSize: 11, color: tokens.colors.fg2, letterSpacing: 0.2 },
    toneSuccess: { backgroundColor: tokens.colors.successSoft },
    textSuccess: { color: tokens.colors.success },
    tonePending: { backgroundColor: tokens.colors.pendingSoft },
    textPending: { color: tokens.colors.pending },
    toneDanger: { backgroundColor: tokens.colors.dangerSoft },
    textDanger: { color: tokens.colors.danger },
    toneAccent: { backgroundColor: 'transparent', borderWidth: StyleSheet.hairlineWidth, borderColor: tokens.colors.accent },
    textAccent: { color: tokens.colors.accent },
    toneSolid: { backgroundColor: tokens.colors.fg },
    textSolid: { color: tokens.colors.bg, fontWeight: '600' },
    tag: {
      minHeight: 20,
      paddingHorizontal: 7,
      borderRadius: tokens.radius.pill,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
      alignItems: 'center',
      justifyContent: 'center',
    },
    tagAccent: { borderColor: tokens.colors.accent },
    tagText: { fontSize: 11, color: tokens.colors.fg3 },
    tagTextAccent: { color: tokens.colors.accent },
  });
}
