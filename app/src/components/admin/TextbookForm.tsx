/**
 * 课本表单：年级、册次 Chip 与名称自动预览。
 */
import React, { useMemo } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { Card, Chip } from '../base';
import { useTheme } from '../../ui/theme';
import { GRADE_OPTIONS, SEMESTER_OPTIONS, textbookName } from './textbook';

export interface TextbookFormProps {
  grade: number | null;
  semester: number | null;
  onGradeChange: (grade: number) => void;
  onSemesterChange: (semester: number) => void;
  error?: string;
  disabled?: boolean;
}

export function TextbookForm({
  grade,
  semester,
  onGradeChange,
  onSemesterChange,
  error,
  disabled,
}: TextbookFormProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const preview = textbookName(grade, semester);

  return (
    <View style={styles.form}>
      <View style={styles.group}>
        <Text style={styles.label}>年级</Text>
        <View style={styles.chips}>
          {GRADE_OPTIONS.map((option) => (
            <Chip
              key={option.value}
              label={option.label}
              active={grade === option.value}
              onPress={disabled ? undefined : () => onGradeChange(option.value)}
            />
          ))}
        </View>
      </View>

      <View style={styles.group}>
        <Text style={styles.label}>册次</Text>
        <View style={styles.chips}>
          {SEMESTER_OPTIONS.map((option) => (
            <Chip
              key={option.value}
              label={option.label}
              active={semester === option.value}
              onPress={disabled ? undefined : () => onSemesterChange(option.value)}
            />
          ))}
        </View>
      </View>

      <Card padding={tokens.spacing.page} style={styles.preview}>
        <Text style={styles.previewLabel}>课本名称（自动生成）</Text>
        <Text style={[styles.previewValue, !preview && styles.previewPlaceholder]}>
          {preview || '请选择年级和册次'}
        </Text>
      </Card>

      {error ? <Text style={styles.error}>● {error}</Text> : null}
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    form: { gap: tokens.spacing.gap12 },
    group: { gap: tokens.spacing.gap },
    label: {
      fontSize: 12,
      fontWeight: '500',
      color: tokens.colors.fg3,
      letterSpacing: 0.3,
    },
    chips: {
      flexDirection: 'row',
      flexWrap: 'wrap',
      gap: tokens.spacing.gap,
    },
    preview: { backgroundColor: tokens.colors.surface2 },
    previewLabel: { fontSize: 11, color: tokens.colors.fg3 },
    previewValue: {
      marginTop: 6,
      fontSize: 20,
      fontWeight: '600',
      color: tokens.colors.fg,
      letterSpacing: 0.3,
    },
    previewPlaceholder: { fontSize: 15, fontWeight: '400', color: tokens.colors.fg3 },
    error: { fontSize: 12, lineHeight: 18, color: tokens.colors.danger },
  });
}
