/**
 * 添加课文：填写单元、标题、正文，自动切句后保存。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useMemo, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { adminApi } from '../../../api/admin';
import { ErrorState, NavBar, Page, PrimaryButton } from '../../../components/base';
import { LessonEditor } from '../../../components/admin/LessonEditor';
import { firstParam } from '../../../components/admin/nav';
import {
  toSaveLessonRequest,
  useLessonDraft,
  validateLessonDraft,
} from '../../../components/admin/lessonDraft';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';

export default function NewLessonScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ textbookId?: string | string[] }>();
  const textbookId = firstParam(params.textbookId);
  const {
    draft,
    setUnitName,
    setTitle,
    setContent,
    mergeAt,
    splitAt,
    setSentenceText,
    regenerate,
  } = useLessonDraft();
  const [saving, setSaving] = useState(false);

  const save = async () => {
    if (!textbookId) {
      toast('课本信息缺失，请返回重试');
      return;
    }
    const message = validateLessonDraft(draft);
    if (message) {
      toast(message);
      return;
    }
    setSaving(true);
    try {
      await adminApi.lessons.create(textbookId, toSaveLessonRequest(draft));
      toast('保存成功');
      router.replace(`/admin/textbooks/${textbookId}`);
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (!textbookId) {
    return (
      <Page header={<NavBar title="添加课文" onBack={() => router.back()} />}>
        <ErrorState message="课本信息缺失，请返回重试" />
      </Page>
    );
  }

  return (
    <Page
      header={<NavBar title="添加课文" onBack={() => router.back()} />}
      footer={
        <View testID="admin-lesson-save" style={styles.footer}>
          <PrimaryButton title="保存" onPress={save} loading={saving} block />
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
        disabled={saving}
      />
      <Text style={styles.tip}>
        保存后，再去给这篇课文上传整段示范音频，学生就能跟读练习。
      </Text>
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
    tip: {
      fontSize: 11,
      lineHeight: 18,
      color: tokens.colors.fg3,
      paddingHorizontal: 2,
    },
  });
}
