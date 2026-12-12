/**
 * 页面容器：安全区 + 可选滚动 + 固定页头/页脚。
 *
 * <p>页脚放在键盘避让区内：软键盘弹出时页脚随内容一起上浮，不被键盘遮挡
 * （安卓边到边显示下系统不再压缩页面高度，需由避让区自行留出键盘高度）。
 */
import React, { useMemo } from 'react';
import {
  KeyboardAvoidingView,
  ScrollView,
  StyleSheet,
  View,
  type RefreshControlProps,
  type ScrollViewInstance,
  type StyleProp,
  type ViewStyle,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useTheme } from '../../ui/theme';

export interface PageProps {
  children: React.ReactNode;
  /** 是否使用滚动容器，默认 true */
  scroll?: boolean;
  contentStyle?: StyleProp<ViewStyle>;
  edges?: ('top' | 'bottom' | 'left' | 'right')[];
  /** 固定在滚动区域上方的页头（导航栏等） */
  header?: React.ReactNode;
  /** 固定在滚动区域下方的页脚（主操作按钮等） */
  footer?: React.ReactNode;
  /** 滚动区域引用：需要程序化定位时传入 */
  scrollRef?: React.RefObject<ScrollViewInstance | null>;
  /** 下拉刷新控件；仅滚动容器生效 */
  refreshControl?: React.ReactElement<RefreshControlProps>;
}

export function Page({
  children,
  scroll = true,
  contentStyle,
  edges,
  header,
  footer,
  scrollRef,
  refreshControl,
}: PageProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <SafeAreaView style={styles.safe} edges={edges ?? ['top', 'bottom']}>
      {header}
      <KeyboardAvoidingView style={styles.flex} behavior="padding">
        {scroll ? (
          <ScrollView
            ref={scrollRef}
            style={styles.flex}
            contentContainerStyle={[styles.content, contentStyle]}
            keyboardShouldPersistTaps="handled"
            showsVerticalScrollIndicator={false}
            refreshControl={refreshControl}
          >
            {children}
          </ScrollView>
        ) : (
          <View style={[styles.flex, contentStyle]}>{children}</View>
        )}
        {footer}
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

export function Screen(props: PageProps) {
  return <Page {...props} />;
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    safe: { flex: 1, backgroundColor: tokens.colors.bg },
    flex: { flex: 1 },
    content: {
      paddingHorizontal: tokens.spacing.page,
      paddingBottom: 24,
      gap: tokens.spacing.gap12,
    },
  });
}
