/**
 * 顶部导航栏：返回、标题（可带副标题）与右侧操作。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useTheme } from '../../ui/theme';

export interface NavBarProps {
  title?: string;
  subtitle?: string;
  onBack?: () => void;
  /** 右侧文字按钮 */
  rightText?: string;
  onRight?: () => void;
  /** 右侧自定义节点（优先于 rightText） */
  rightNode?: React.ReactNode;
  /** 返回图标文案，默认「‹」 */
  backIcon?: string;
}

export function NavBar({
  title,
  subtitle,
  onBack,
  rightText,
  onRight,
  rightNode,
  backIcon = '‹',
}: NavBarProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.bar}>
      <Pressable
        style={styles.side}
        onPress={onBack}
        hitSlop={12}
        disabled={!onBack}
        accessibilityRole={onBack ? 'button' : undefined}
        accessibilityLabel={onBack ? '返回' : undefined}
      >
        {onBack ? <Text style={styles.back}>{backIcon}</Text> : null}
      </Pressable>
      <View style={styles.titleWrap}>
        {title ? (
          <Text style={styles.title} numberOfLines={1}>
            {title}
          </Text>
        ) : null}
        {subtitle ? (
          <Text style={styles.subtitle} numberOfLines={1}>
            {subtitle}
          </Text>
        ) : null}
      </View>
      <Pressable
        style={[styles.side, styles.sideRight]}
        onPress={onRight}
        hitSlop={12}
        disabled={!onRight && !rightNode}
      >
        {rightNode ?? (rightText ? <Text style={styles.action}>{rightText}</Text> : null)}
      </Pressable>
    </View>
  );
}

/** 顶部栏别名（后续页面两种命名均可）。 */
export const TopBar = NavBar;

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    bar: {
      minHeight: 52,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 10,
      paddingHorizontal: tokens.spacing.page,
    },
    side: { width: 44, minHeight: 44, justifyContent: 'center' },
    sideRight: { alignItems: 'flex-end', width: 'auto', minWidth: 44 },
    back: {
      fontSize: 30,
      lineHeight: 32,
      color: tokens.colors.fg,
      marginTop: -2,
    },
    titleWrap: { flex: 1, alignItems: 'center', justifyContent: 'center' },
    title: {
      fontSize: 17,
      fontWeight: '600',
      color: tokens.colors.fg,
      letterSpacing: 0.2,
      textAlign: 'center',
    },
    subtitle: {
      marginTop: 2,
      fontSize: 11,
      color: tokens.colors.fg3,
      textAlign: 'center',
    },
    action: { fontSize: 13, fontWeight: '600', color: tokens.colors.accent },
  });
}
