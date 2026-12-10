/**
 * 编辑课文：修改单元、标题、正文与句子，进入示范音频或删除课文。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../api/client';
import { adminApi } from '../../../../api/admin';
import type { AdminLessonDetail } from '../../../../api/types';
import {
  Card,
  DangerButton,
  ErrorState,
  LoadingBlock,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
} from '../../../../components/base';
import { LessonEditor } from '../../../../components/admin/LessonEditor';
import { firstParam } from '../../../../components/admin/nav';
import {
  createLessonDraftFromDetail,
  toSaveLessonRequest,
  useLessonDraft,
  validateLessonDraft,
} from '../../../../components/admin/lessonDraft';
import { useConfirm, useToast } from '../../../../ui/feedback';
import { useTheme } from '../../../../ui/theme';

export default function EditLessonScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id?: string | string[] }>();
  const lessonId = firstParam(params.id);
  const {
    draft,
    reset,
    setUnitName,
    setTitle,
    setContent,
    mergeAt,
    splitAt,
    setSentenceText,
    regenerate,
  } = useLessonDraft();
  const [lesson, setLesson] = useState<AdminLessonDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const loadedIdRef = useRef<string | null>(null);

  const load = useCallback(async () => {
    if (!lessonId) {
      setError('课文信息缺失，请返回重试');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const detail = await adminApi.lessons.detail(lessonId);
      setLesson(detail);
      reset(createLessonDraftFromDetail(detail));
      loadedIdRef.current = lessonId;
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [lessonId, reset]);

  useFocusEffect(
    useCallback(() => {
      if (loadedIdRef.current !== lessonId) {
        void load();
      }
    }, [lessonId, load]),
  );

  const save = async () => {
    const message = validateLessonDraft(draft);
    if (message) {
      toast(message);
      return;
    }
    setSaving(true);
    try {
      await adminApi.lessons.update(lessonId, toSaveLessonRequest(draft));
      toast('保存成功');
      router.back();
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    const confirmed = await confirm({
      title: '删除课文',
      message: '删除后学生将无法再练习该课文，已有朗读记录仍会保留',
      confirmText: '删除',
      danger: true,
    });
    if (!confirmed || !lesson) {
      return;
    }
    setDeleting(true);
    try {
      await adminApi.lessons.remove(lessonId);
      router.replace(`/admin/textbooks/${lesson.textbookId}`);
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setDeleting(false);
    }
  };

  const header = <NavBar title="编辑课文" onBack={() => router.back()} />;

  if (loading) {
    return (
      <Page header={header}>
        <LoadingBlock text="正在加载课文…" />
      </Page>
    );
  }

  if (error) {
    return (
      <Page header={header}>
        <ErrorState message={error} onRetry={load} />
      </Page>
    );
  }

  const busy = saving || deleting;

  return (
    <Page
      header={header}
      footer={
        <View testID="admin-lesson-save" style={styles.footer}>
          <PrimaryButton title="保存" onPress={save} loading={saving} disabled={deleting} block />
        </View>
      }
    >
      <LessonEditor
        draft={draft}
        onUnitNameChange={setUnitName}
        onTitleChange={setTitle}
        onContentChange={setContent}
        onMerge={mergeAt}
        onSplit={splitAt}
        onSentenceChange={setSentenceText}
        onRegenerate={regenerate}
        disabled={busy}
      />

      <Card padding={tokens.spacing.page} style={styles.audioCard}>
        <Text style={styles.cardTitle}>示范音频</Text>
        <Text style={styles.cardHint}>上传整段录音后会自动定位每句时间，可逐句试听微调。</Text>
        <View testID="admin-lesson-audio" style={styles.cardButton}>
          <SecondaryButton
            title="示范音频"
            onPress={() => router.push(`/admin/lessons/${lessonId}/audio`)}
            disabled={busy}
            block
          />
        </View>
      </Card>

      <Card padding={tokens.spacing.page} style={styles.dangerCard}>
        <View testID="admin-lesson-delete">
          <DangerButton title="删除课文" onPress={remove} loading={deleting} disabled={saving} block />
        </View>
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    footer: {
      paddingHorizontal: tokens.spacing.page,
      paddingVertical: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    audioCard: { gap: tokens.spacing.gap },
    cardTitle: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    cardHint: { fontSize: 11.5, lineHeight: 18, color: tokens.colors.fg3 },
    cardButton: { marginTop: 2 },
    dangerCard: { marginTop: tokens.spacing.gap },
  });
}
