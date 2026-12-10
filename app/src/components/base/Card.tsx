/**
 * 卡片容器：surface 底 + 大圆角；可选内边距。
 */
import React, { useMemo } from 'react';
import { StyleSheet, View, type StyleProp, type ViewStyle } from 'react-native';
import { useTheme } from '../../ui/theme';

export interface CardProps {
  children: React.ReactNode;
  style?: StyleProp<ViewStyle>;
  /** 内边距（默认 0，由内容自行控制） */
  padding?: number;
  /** 圆角档位：card=20 / item=18，默认 item */
  radius?: 'card' | 'item';
  onLayout?: (event: import('react-native').LayoutChangeEvent) => void;
}

export function Card({ children, style, padding = 0, radius = 'item', onLayout }: CardProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View
      style={[
        styles.card,
        { borderRadius: radius === 'card' ? tokens.radius.card : tokens.radius.item, padding },
        style,
      ]}
      onLayout={onLayout}
    >
      {children}
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: {
      backgroundColor: tokens.colors.surface,
      overflow: 'hidden',
    },
  });
}
