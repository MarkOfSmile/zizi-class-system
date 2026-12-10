/**
 * 空态、错误态、骨架屏与加载块。
 *
 * <p>空态与错误态的圆环图标（72 圆环内 30px 线性图标），图标色相由调用方按业务语义
 * 从 `iconTones` 中选择。
 */
import React, { useMemo } from 'react';
import { ActivityIndicator, StyleSheet, Text, View } from 'react-native';
import { iconToneColors, type IconTone } from '../../ui/iconTones';
import { useTheme } from '../../ui/theme';
import { SecondaryButton } from './Buttons';
import { Icon, type IconName } from './Icon';

export interface EmptyStateProps {
  title: string;
  description?: string;
  actionLabel?: string;
  onAction?: () => void;
  /** 线性图标名（默认 info） */
  icon?: IconName;
  /** 图标色相（默认 slate） */
  tone?: IconTone;
}

/** 圆环内线性图标尺寸。 */
const STATE_ICON_SIZE = 30;

/** 空态 / 错误态共用的圆环图标。 */
function StateIcon({ icon, tone }: { icon: IconName; tone: IconTone }) {
  const { tokens, themeName } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.iconCircle}>
      <Icon name={icon} color={iconToneColors(tone, themeName).color} size={STATE_ICON_SIZE} />
    </View>
  );
}

export function EmptyState({
  title,
  description,
  actionLabel,
  onAction,
  icon = 'info',
  tone = 'slate',
}: EmptyStateProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.state}>
      <StateIcon icon={icon} tone={tone} />
      <Text style={styles.title}>{title}</Text>
      {description ? <Text style={styles.description}>{description}</Text> : null}
      {actionLabel && onAction ? (
        <SecondaryButton title={actionLabel} onPress={onAction} compact style={styles.action} />
      ) : null}
    </View>
  );
}

export function ErrorState({
  message,
  onRetry,
  title = '加载失败',
  retryLabel = '重新加载',
}: {
  message: string;
  onRetry?: () => void;
  title?: string;
  retryLabel?: string;
}) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.state}>
      <StateIcon icon="alert" tone="danger" />
      <Text style={styles.title}>{title}</Text>
      <Text style={styles.description}>{message}</Text>
      {onRetry ? (
        <SecondaryButton title={retryLabel} onPress={onRetry} compact style={styles.action} />
      ) : null}
    </View>
  );
}

export function SkeletonList({ rows = 3 }: { rows?: number }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.skeletonWrap}>
      {Array.from({ length: rows }).map((_, index) => (
        <View key={`skeleton-${index}`} style={styles.skeletonCard}>
          <View style={styles.skeletonThumb} />
          <View style={styles.skeletonLines}>
            <View style={[styles.skeletonLine, { width: '88%' }]} />
            <View style={[styles.skeletonLine, { width: '56%' }]} />
            <View style={[styles.skeletonLine, { width: '38%', height: 20 }]} />
          </View>
        </View>
      ))}
    </View>
  );
}

export function LoadingBlock({ text = '加载中…' }: { text?: string }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.loading}>
      <ActivityIndicator color={tokens.colors.accent} />
      <Text style={styles.loadingText}>{text}</Text>
    </View>
  );
}

/** 全屏启动/会话恢复加载态。 */
export function LoadingScreen({ text = '正在进入…' }: { text?: string }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.loadingScreen}>
      <View style={styles.loadingLogo}>
        <Text style={styles.loadingLogoText}>远</Text>
      </View>
      <ActivityIndicator color={tokens.colors.accent} />
      <Text style={styles.loadingText}>{text}</Text>
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    state: {
      alignItems: 'center',
      paddingHorizontal: 24,
      paddingVertical: 32,
      gap: 8,
      textAlign: 'center',
    },
    iconCircle: {
      width: 72,
      height: 72,
      marginBottom: 4,
      borderRadius: 36,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.line,
    },
    title: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg, textAlign: 'center' },
    description: {
      maxWidth: 280,
      fontSize: 13,
      lineHeight: 20,
      color: tokens.colors.fg3,
      textAlign: 'center',
    },
    action: { marginTop: 12 },
    skeletonWrap: { gap: 10 },
    skeletonCard: {
      flexDirection: 'row',
      gap: 12,
      padding: 10,
      borderRadius: tokens.radius.item,
      backgroundColor: tokens.colors.surface,
    },
    skeletonThumb: {
      width: 76,
      aspectRatio: 3 / 4,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface3,
    },
    skeletonLines: { flex: 1, justifyContent: 'center', gap: 12 },
    skeletonLine: { height: 12, borderRadius: 6, backgroundColor: tokens.colors.surface3 },
    loading: { alignItems: 'center', paddingVertical: 40, gap: 10 },
    loadingText: { fontSize: 12, color: tokens.colors.fg3 },
    loadingScreen: {
      flex: 1,
      alignItems: 'center',
      justifyContent: 'center',
      gap: 14,
      backgroundColor: tokens.colors.bg,
    },
    loadingLogo: {
      width: 46,
      height: 46,
      borderRadius: 14,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.accent,
      marginBottom: 4,
    },
    loadingLogoText: { fontSize: 20, fontWeight: '700', color: tokens.colors.onAccent },
  });
}
