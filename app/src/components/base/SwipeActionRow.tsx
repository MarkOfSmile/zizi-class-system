/**
 * 左滑操作行：内容默认贴左，左滑露出右侧删除动作；同一列表由父级控制只展开一行。
 *
 * <p>用 RN 自带 PanResponder + Animated 实现，不引入手势库；只有水平位移超过
 * 8px 且明显大于纵向位移时才接管，避免与页面纵向滚动冲突。展开状态下点内容区
 * 只收起动作，不触发内容自身的点击。
 */
import React, { useEffect, useMemo, useState } from 'react';
import {
  Animated,
  PanResponder,
  Pressable,
  StyleSheet,
  Text,
  View,
  type PanResponderGestureState,
  type StyleProp,
  type ViewStyle,
} from 'react-native';
import { useTheme } from '../../ui/theme';

/** 右侧动作区宽度。 */
const ACTION_WIDTH = 76;

export interface SwipeActionRowProps {
  children: React.ReactNode;
  /** 是否展开（父级保证同一列表只有一个 true）。 */
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** 动作点击（通常弹二次确认）。 */
  onAction: () => void;
  actionLabel?: string;
  actionAccessibilityLabel?: string;
  /** 删除请求进行中时禁用滑动。 */
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
}

export function SwipeActionRow({
  children,
  open,
  onOpenChange,
  onAction,
  actionLabel = '删除',
  actionAccessibilityLabel,
  disabled = false,
  style,
}: SwipeActionRowProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [translateX] = useState(() => new Animated.Value(0));

  useEffect(() => {
    Animated.timing(translateX, {
      toValue: open ? -ACTION_WIDTH : 0,
      duration: 160,
      useNativeDriver: true,
    }).start();
  }, [open, translateX]);

  const panResponder = useMemo(() => {
    // 手势内的起始位移放在闭包里，避免在渲染期读写 ref；先按展开态给基线，动画停止回调再校准。
    let startX = open ? -ACTION_WIDTH : 0;
    return PanResponder.create({
      onMoveShouldSetPanResponder: (_event, gesture: PanResponderGestureState) =>
        !disabled &&
        Math.abs(gesture.dx) > 8 &&
        Math.abs(gesture.dx) > Math.abs(gesture.dy) * 1.2,
      onMoveShouldSetPanResponderCapture: (_event, gesture: PanResponderGestureState) =>
        !disabled &&
        Math.abs(gesture.dx) > 8 &&
        Math.abs(gesture.dx) > Math.abs(gesture.dy) * 1.2,
      onPanResponderTerminationRequest: () => false,
      onPanResponderGrant: () => {
        translateX.stopAnimation((value) => {
          startX = value;
        });
      },
      onPanResponderMove: (_event, gesture: PanResponderGestureState) => {
        const next = Math.min(0, Math.max(-ACTION_WIDTH, startX + gesture.dx));
        translateX.setValue(next);
      },
      onPanResponderRelease: (_event, gesture: PanResponderGestureState) => {
        const next = Math.min(0, Math.max(-ACTION_WIDTH, startX + gesture.dx));
        const shouldOpen = next <= -ACTION_WIDTH / 2 || gesture.vx < -0.5;
        if (shouldOpen === open) {
          Animated.timing(translateX, {
            toValue: shouldOpen ? -ACTION_WIDTH : 0,
            duration: 160,
            useNativeDriver: true,
          }).start();
          return;
        }
        onOpenChange(shouldOpen);
      },
      onPanResponderTerminate: () => {
        Animated.timing(translateX, {
          toValue: open ? -ACTION_WIDTH : 0,
          duration: 160,
          useNativeDriver: true,
        }).start();
      },
    });
  }, [disabled, onOpenChange, open, translateX]);

  return (
    <View style={[styles.wrap, style]}>
      <View style={styles.actionLayer}>
        <Pressable
          onPress={onAction}
          disabled={disabled}
          accessibilityRole="button"
          accessibilityLabel={actionAccessibilityLabel ?? actionLabel}
          style={({ pressed }) => [
            styles.action,
            pressed && styles.actionPressed,
            disabled && styles.actionDisabled,
          ]}
        >
          <Text style={styles.actionText}>{actionLabel}</Text>
        </Pressable>
      </View>
      <Animated.View
        style={[styles.content, { transform: [{ translateX }] }]}
        {...panResponder.panHandlers}
      >
        {children}
        {open ? (
          <Pressable
            style={StyleSheet.absoluteFill}
            onPress={() => onOpenChange(false)}
            accessibilityRole="button"
            accessibilityLabel="收起删除操作"
          />
        ) : null}
      </Animated.View>
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    wrap: { overflow: 'hidden' },
    actionLayer: {
      position: 'absolute',
      top: 0,
      right: 0,
      bottom: 0,
      width: ACTION_WIDTH,
      backgroundColor: tokens.colors.danger,
    },
    action: {
      flex: 1,
      alignItems: 'center',
      justifyContent: 'center',
      paddingHorizontal: 8,
    },
    actionPressed: { opacity: 0.82 },
    actionDisabled: { opacity: 0.5 },
    actionText: {
      fontSize: 13,
      fontWeight: '600',
      color: tokens.colors.onAccent,
    },
    content: { backgroundColor: tokens.colors.surface },
  });
}
