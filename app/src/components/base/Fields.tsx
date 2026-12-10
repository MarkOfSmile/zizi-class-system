/**
 * 表单基座：搜索框、输入框与只读表单行。
 */
import React, { useMemo } from 'react';
import {
  StyleSheet,
  Text,
  TextInput,
  View,
  type StyleProp,
  type TextInputProps,
  type ViewStyle,
} from 'react-native';
import { useTheme } from '../../ui/theme';

export interface SearchFieldProps {
  value: string;
  onChangeText: (text: string) => void;
  placeholder?: string;
  onSubmitEditing?: () => void;
  style?: StyleProp<ViewStyle>;
}

export function SearchField({
  value,
  onChangeText,
  placeholder = '搜索',
  onSubmitEditing,
  style,
}: SearchFieldProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={[styles.search, style]}>
      <Text style={styles.searchIcon}>⌕</Text>
      <TextInput
        value={value}
        onChangeText={onChangeText}
        placeholder={placeholder}
        placeholderTextColor={tokens.colors.fg3}
        style={styles.searchInput}
        returnKeyType="search"
        onSubmitEditing={onSubmitEditing}
      />
    </View>
  );
}

export interface TextFieldProps extends TextInputProps {
  label?: string;
  /** 右侧说明（字数统计等） */
  hint?: string;
  error?: string;
  /** 必填星号 */
  required?: boolean;
  style?: StyleProp<ViewStyle>;
  inputStyle?: TextInputProps['style'];
}

export function TextField({
  label,
  hint,
  error,
  required,
  style,
  inputStyle,
  multiline,
  ...props
}: TextFieldProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={style}>
      {label ? (
        <View style={styles.labelRow}>
          <Text style={styles.label}>
            {label}
            {required ? <Text style={styles.required}> *</Text> : null}
          </Text>
          {hint ? <Text style={styles.hint}>{hint}</Text> : null}
        </View>
      ) : null}
      <View
        style={[
          styles.field,
          multiline && styles.fieldMultiline,
          error ? styles.fieldError : null,
        ]}
      >
        <TextInput
          placeholderTextColor={tokens.colors.fg3}
          selectionColor={tokens.colors.accent}
          style={[styles.input, multiline && styles.inputMultiline, inputStyle]}
          multiline={multiline}
          {...props}
        />
      </View>
      {error ? <Text style={styles.error}>● {error}</Text> : null}
    </View>
  );
}

export function FormRow({ label, children }: { label: string; children: React.ReactNode }) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={styles.formRow}>
      <Text style={styles.formLabel}>{label}</Text>
      <View style={styles.formValue}>{children}</View>
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    search: {
      minHeight: 44,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 8,
      paddingHorizontal: 14,
      borderRadius: 14,
      backgroundColor: tokens.colors.surface2,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.line,
    },
    searchIcon: { fontSize: 18, color: tokens.colors.fg3, marginTop: -2 },
    searchInput: {
      flex: 1,
      minWidth: 0,
      height: 44,
      fontSize: 14,
      color: tokens.colors.fg,
      paddingVertical: 0,
    },
    labelRow: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      marginBottom: 8,
    },
    label: { fontSize: 12, fontWeight: '500', color: tokens.colors.fg3, letterSpacing: 0.3 },
    required: { color: tokens.colors.accent },
    hint: { fontSize: 11, color: tokens.colors.fg3 },
    field: {
      minHeight: 46,
      justifyContent: 'center',
      paddingHorizontal: 14,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.line,
    },
    fieldMultiline: { minHeight: 84, paddingVertical: 12 },
    fieldError: { borderColor: tokens.colors.danger },
    input: { fontSize: 14, color: tokens.colors.fg, paddingVertical: 0 },
    inputMultiline: { minHeight: 60, textAlignVertical: 'top', lineHeight: 21 },
    error: { marginTop: 6, fontSize: 11, color: tokens.colors.danger },
    formRow: {
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    formLabel: { fontSize: 11, color: tokens.colors.fg3 },
    formValue: { marginTop: 4 },
  });
}
