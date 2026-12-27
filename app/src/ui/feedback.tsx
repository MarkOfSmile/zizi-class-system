/**
 * 全局反馈：轻提示与二次确认弹窗（明暗主题化）。
 */
import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { Keyboard, Modal, Platform, Pressable, StyleSheet, Text, View } from 'react-native';
import { useTheme } from './theme';

type ToastFn = (message: string) => void;

export interface ConfirmOptions {
  title: string;
  message?: string;
  confirmText?: string;
  cancelText?: string;
  danger?: boolean;
}

type ConfirmFn = (options: ConfirmOptions) => Promise<boolean>;

const ToastContext = createContext<ToastFn | null>(null);
const ConfirmContext = createContext<ConfirmFn | null>(null);

interface ConfirmState {
  options: ConfirmOptions;
  resolve: (result: boolean) => void;
}

export function FeedbackProvider({ children }: { children: React.ReactNode }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [toast, setToast] = useState<string | null>(null);
  const [confirmState, setConfirmState] = useState<ConfirmState | null>(null);
  const [keyboardHeight, setKeyboardHeight] = useState(0);
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    const showEvent = Platform.OS === 'ios' ? 'keyboardWillShow' : 'keyboardDidShow';
    const hideEvent = Platform.OS === 'ios' ? 'keyboardWillHide' : 'keyboardDidHide';
    const showSub = Keyboard.addListener(showEvent, (event) => {
      setKeyboardHeight(event.endCoordinates?.height ?? 0);
    });
    const hideSub = Keyboard.addListener(hideEvent, () => setKeyboardHeight(0));
    return () => {
      showSub.remove();
      hideSub.remove();
    };
  }, []);

  const showToast = useCallback<ToastFn>((message) => {
    if (timerRef.current) {
      clearTimeout(timerRef.current);
    }
    setToast(message);
    timerRef.current = setTimeout(() => setToast(null), 2200);
  }, []);

  const confirm = useCallback<ConfirmFn>((options) => {
    return new Promise<boolean>((resolve) => {
      setConfirmState({ options, resolve });
    });
  }, []);

  const close = useCallback((result: boolean) => {
    setConfirmState((current) => {
      current?.resolve(result);
      return null;
    });
  }, []);

  return (
    <ToastContext.Provider value={showToast}>
      <ConfirmContext.Provider value={confirm}>
        {children}
        {toast ? (
          <View pointerEvents="none" style={[styles.toastWrap, { bottom: 64 + keyboardHeight }]}>
            <View style={styles.toastBox}>
              <Text style={styles.toastText}>{toast}</Text>
            </View>
          </View>
        ) : null}
        <Modal
          visible={confirmState !== null}
          transparent
          animationType="fade"
          onRequestClose={() => close(false)}
        >
          <View style={styles.mask}>
            <View style={styles.dialog}>
              <Text style={styles.dialogTitle}>{confirmState?.options.title}</Text>
              {confirmState?.options.message ? (
                <Text style={styles.dialogMessage}>{confirmState.options.message}</Text>
              ) : null}
              <View style={styles.dialogButtons}>
                <Pressable
                  style={[styles.dialogButton, styles.dialogGhost]}
                  onPress={() => close(false)}
                >
                  <Text style={styles.dialogGhostText}>
                    {confirmState?.options.cancelText ?? '取消'}
                  </Text>
                </Pressable>
                <Pressable
                  style={[
                    styles.dialogButton,
                    confirmState?.options.danger ? styles.dialogDanger : styles.dialogPrimary,
                  ]}
                  onPress={() => close(true)}
                >
                  <Text style={styles.dialogPrimaryText}>
                    {confirmState?.options.confirmText ?? '确定'}
                  </Text>
                </Pressable>
              </View>
            </View>
          </View>
        </Modal>
      </ConfirmContext.Provider>
    </ToastContext.Provider>
  );
}

export function useToast(): ToastFn {
  const context = useContext(ToastContext);
  if (!context) {
    throw new Error('useToast 必须在 FeedbackProvider 内使用');
  }
  return context;
}

export function useConfirm(): ConfirmFn {
  const context = useContext(ConfirmContext);
  if (!context) {
    throw new Error('useConfirm 必须在 FeedbackProvider 内使用');
  }
  return context;
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    toastWrap: {
      position: 'absolute',
      left: 0,
      right: 0,
      bottom: 64,
      alignItems: 'center',
      zIndex: 300,
    },
    toastBox: {
      maxWidth: 300,
      backgroundColor: tokens.colors.fg,
      borderRadius: tokens.radius.pill,
      paddingHorizontal: 16,
      paddingVertical: 10,
    },
    toastText: { color: tokens.colors.bg, fontSize: 12, lineHeight: 18, textAlign: 'center' },
    mask: {
      flex: 1,
      backgroundColor: tokens.colors.scrim,
      alignItems: 'center',
      justifyContent: 'center',
      paddingHorizontal: 34,
    },
    dialog: {
      width: '100%',
      maxWidth: 316,
      backgroundColor: tokens.colors.surface2,
      borderRadius: tokens.radius.dialog,
      paddingHorizontal: 20,
      paddingTop: 24,
      paddingBottom: 18,
    },
    dialogTitle: {
      fontSize: 16.5,
      fontWeight: '600',
      color: tokens.colors.fg,
      textAlign: 'center',
    },
    dialogMessage: {
      marginTop: 9,
      fontSize: 12.5,
      lineHeight: 22,
      color: tokens.colors.fg2,
      textAlign: 'center',
    },
    dialogButtons: { marginTop: 18, flexDirection: 'row', gap: 9 },
    dialogButton: {
      flex: 1,
      minHeight: 42,
      borderRadius: tokens.radius.pill,
      alignItems: 'center',
      justifyContent: 'center',
    },
    dialogGhost: {
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
    },
    dialogPrimary: { backgroundColor: tokens.colors.accent },
    dialogDanger: { backgroundColor: tokens.colors.danger },
    dialogGhostText: { fontSize: 13.5, fontWeight: '600', color: tokens.colors.fg2 },
    dialogPrimaryText: { fontSize: 13.5, fontWeight: '600', color: tokens.colors.onAccent },
  });
}
