/**
 * 底部弹层：遮罩点击关闭，内容区自行滚动，主题化。
 *
 * <p>`header` 固定在内容区上方（搜索、筛选等不随列表滚动），`footer` 固定在内容区下方；
 * 内容区保持为唯一纵向滚动容器，需要列表时直接铺在 children 里，不要再在 children
 * 内嵌纵向滚动容器（安卓会锁住手势）。
 */
import React, { useMemo, useState } from 'react';
import {
  KeyboardAvoidingView,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  useWindowDimensions,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useTheme } from '../../ui/theme';

export interface BottomSheetProps {
  visible: boolean;
  title?: string;
  onClose: () => void;
  children: React.ReactNode;
  /** 固定在滚动区上方的页头（搜索、筛选等） */
  header?: React.ReactNode;
  /** 固定在滚动区下方的页脚（如主操作按钮） */
  footer?: React.ReactNode;
  /** 内容区最大高度占屏比，默认 0.82 */
  maxHeightRatio?: number;
}

export function BottomSheet({
  visible,
  title,
  onClose,
  children,
  header,
  footer,
  maxHeightRatio = 0.82,
}: BottomSheetProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const insets = useSafeAreaInsets();
  const { height } = useWindowDimensions();
  // 键盘展开时面板最大高度跟着收缩，避免被顶到状态栏之外。
  const [availableHeight, setAvailableHeight] = useState(height);
  const sheetMaxHeight = Math.max(
    0,
    Math.min(height * maxHeightRatio, availableHeight - insets.top - 8),
  );
  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose}>
      <KeyboardAvoidingView style={styles.flex} behavior="padding">
        <View
          style={styles.mask}
          onLayout={(event) => setAvailableHeight(event.nativeEvent.layout.height)}
        >
          <Pressable style={StyleSheet.absoluteFill} onPress={onClose} />
          <View style={[styles.sheet, { paddingBottom: 16 + insets.bottom, maxHeight: sheetMaxHeight }]}>
            <View style={styles.handle} />
            {title ? <Text style={styles.title}>{title}</Text> : null}
            {header ? <View style={styles.header}>{header}</View> : null}
            <ScrollView
              style={styles.body}
              contentContainerStyle={styles.bodyContent}
              keyboardShouldPersistTaps="handled"
              showsVerticalScrollIndicator={false}
            >
              {children}
            </ScrollView>
            {footer ? <View style={styles.footer}>{footer}</View> : null}
          </View>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    flex: { flex: 1 },
    mask: { flex: 1, backgroundColor: tokens.colors.scrim, justifyContent: 'flex-end' },
    sheet: {
      backgroundColor: tokens.colors.surface,
      borderTopLeftRadius: tokens.radius.dialog,
      borderTopRightRadius: tokens.radius.dialog,
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 10,
    },
    handle: {
      alignSelf: 'center',
      width: 36,
      height: 4,
      borderRadius: 2,
      backgroundColor: tokens.colors.lineStrong,
      marginBottom: 8,
    },
    title: {
      fontSize: 14,
      fontWeight: '600',
      color: tokens.colors.fg,
      textAlign: 'center',
      paddingBottom: 10,
      borderBottomWidth: StyleSheet.hairlineWidth,
      borderBottomColor: tokens.colors.line,
    },
    body: { flexGrow: 0, flexShrink: 1 },
    bodyContent: { paddingTop: 10 },
    header: { paddingTop: 10, gap: 8 },
    footer: { paddingTop: 10 },
  });
}
