/**
 * 课文编辑表单：单元、标题、正文与可合并/拆分/改字的句子列表。
 */
import React, { useMemo, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Card, SecondaryButton, TextField } from '../base';
import { useConfirm } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';
import type { LessonDraft } from './lessonDraft';

export interface LessonEditorProps {
  draft: LessonDraft;
  onUnitNameChange: (value: string) => void;
  onTitleChange: (value: string) => void;
  onContentChange: (value: string) => void;
  onMerge: (index: number) => void;
  onSplit: (index: number) => void;
  onSentenceChange: (index: number, value: string) => void;
  onRegenerate: () => void;
  disabled?: boolean;
}

function canSplit(text: string): boolean {
  return text.trim().split(/\s+/).filter(Boolean).length >= 2;
}

export function LessonEditor({
  draft,
  onUnitNameChange,
  onTitleChange,
  onContentChange,
  onMerge,
  onSplit,
  onSentenceChange,
  onRegenerate,
  disabled,
}: LessonEditorProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const confirm = useConfirm();
  const [editingIndex, setEditingIndex] = useState<number | null>(null);

  const regenerate = async () => {
    const confirmed = await confirm({
      title: '重新切句',
      message: '会按标点重新切分正文，手动合并、拆分和改字会被覆盖。',
      confirmText: '重新切句',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    setEditingIndex(null);
    onRegenerate();
  };

  const merge = (index: number) => {
    setEditingIndex(null);
    onMerge(index);
  };

  const split = (index: number) => {
    setEditingIndex(null);
    onSplit(index);
  };

  const toggleEdit = (index: number) => {
    setEditingIndex((current) => (current === index ? null : index));
  };

  return (
    <View style={styles.form}>
      <TextField
        label="单元"
        required
        value={draft.unitName}
        onChangeText={onUnitNameChange}
        placeholder="例如 Unit 1"
        maxLength={50}
        editable={!disabled}
      />

      <TextField
        label="标题"
        required
        value={draft.title}
        onChangeText={onTitleChange}
        placeholder="例如 Hello"
        maxLength={50}
        editable={!disabled}
      />

      <TextField
        label="英文正文"
        required
        multiline
        testID="admin-lesson-content"
        value={draft.content}
        onChangeText={onContentChange}
        placeholder="粘贴或输入整篇英文，句末用 . ! ? 分隔"
        editable={!disabled}
        inputStyle={styles.contentInput}
      />

      <Card padding={tokens.spacing.page} style={styles.sentencesCard}>
        <View style={styles.sentenceHeader}>
          <View style={styles.sentenceHeaderText}>
            <Text style={styles.sentenceTitle}>已自动切成 {draft.sentences.length} 句</Text>
            <Text style={styles.sentenceHint}>可以合并、拆分或改字</Text>
          </View>
          <SecondaryButton
            title="重新切句"
            onPress={regenerate}
            disabled={disabled}
            compact
          />
        </View>

        {draft.sentences.length === 0 ? (
          <Text style={styles.emptySentences}>粘贴完整英文后，这里会自动切成句子。</Text>
        ) : (
          <View>
            {draft.sentences.map((sentence, index) => {
              const editing = editingIndex === index;
              const splitEnabled = canSplit(sentence.text) && !disabled;
              const mergeEnabled = index < draft.sentences.length - 1 && !disabled;
              return (
                <View
                  key={index}
                  style={[styles.sentenceRow, index > 0 && styles.sentenceDivider]}
                >
                  <View style={styles.sentenceSeq}>
                    <Text style={styles.sentenceSeqText}>{index + 1}</Text>
                  </View>
                  <View style={styles.sentenceBody}>
                    {editing ? (
                      <TextField
                        value={sentence.text}
                        onChangeText={(value) => onSentenceChange(index, value)}
                        multiline
                        autoFocus
                        editable={!disabled}
                        inputStyle={styles.sentenceInput}
                      />
                    ) : (
                      <Text style={styles.sentenceText}>{sentence.text}</Text>
                    )}
                    <View style={styles.ops}>
                      <SentenceOp
                        label="合并"
                        disabled={!mergeEnabled}
                        accessibilityLabel={`合并第 ${index + 1} 句`}
                        onPress={() => merge(index)}
                      />
                      <SentenceOp
                        label="拆分"
                        disabled={!splitEnabled}
                        accessibilityLabel={`拆分第 ${index + 1} 句`}
                        onPress={() => split(index)}
                      />
                      <SentenceOp
                        label={editing ? '完成' : '改字'}
                        disabled={Boolean(disabled)}
                        accessibilityLabel={editing ? `完成第 ${index + 1} 句改字` : `修改第 ${index + 1} 句文字`}
                        onPress={() => toggleEdit(index)}
                      />
                    </View>
                  </View>
                </View>
              );
            })}
          </View>
        )}
      </Card>
    </View>
  );
}

function SentenceOp({
  label,
  onPress,
  disabled,
  accessibilityLabel,
}: {
  label: string;
  onPress: () => void;
  disabled?: boolean;
  accessibilityLabel: string;
}) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <Pressable
      onPress={onPress}
      disabled={disabled}
      hitSlop={8}
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel}
      accessibilityState={{ disabled: Boolean(disabled) }}
      style={[styles.op, disabled && styles.opDisabled]}
    >
      <Text style={styles.opText}>{label}</Text>
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    form: { gap: tokens.spacing.gap12 },
    contentInput: { minHeight: 110 },
    sentencesCard: { gap: tokens.spacing.gap12 },
    sentenceHeader: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: tokens.spacing.gap12,
    },
    sentenceHeaderText: { flex: 1, minWidth: 0, gap: 4 },
    sentenceTitle: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    sentenceHint: { fontSize: 11, color: tokens.colors.fg3 },
    emptySentences: { fontSize: 12, lineHeight: 18, color: tokens.colors.fg3 },
    sentenceRow: {
      flexDirection: 'row',
      alignItems: 'flex-start',
      gap: tokens.spacing.gap,
      paddingVertical: tokens.spacing.gap12,
    },
    sentenceDivider: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    sentenceSeq: {
      width: 24,
      height: 24,
      borderRadius: tokens.radius.thumb,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface2,
    },
    sentenceSeqText: {
      fontSize: 11,
      fontWeight: '600',
      color: tokens.colors.fg2,
      fontVariant: ['tabular-nums'],
    },
    sentenceBody: { flex: 1, minWidth: 0, gap: tokens.spacing.gap },
    sentenceText: { fontSize: 14, lineHeight: 21, color: tokens.colors.fg },
    sentenceInput: { minHeight: 58 },
    ops: { flexDirection: 'row', alignItems: 'center', gap: tokens.spacing.gap12 },
    op: { minHeight: 28, justifyContent: 'center' },
    opDisabled: { opacity: 0.35 },
    opText: { fontSize: 12, fontWeight: '500', color: tokens.colors.accent },
  });
}
