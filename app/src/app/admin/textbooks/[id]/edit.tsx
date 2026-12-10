/**
 * 修改课本：调整年级/册次或删除课本。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { ApiError, errorMessage } from '../../../../api/client';
import { adminApi } from '../../../../api/admin';
import {
  Card,
  DangerButton,
  ErrorState,
  LoadingBlock,
  NavBar,
  Page,
  PrimaryButton,
} from '../../../../components/base';
import { TextbookForm } from '../../../../components/admin/TextbookForm';
import { firstParam } from '../../../../components/admin/nav';
import { useConfirm, useToast } from '../../../../ui/feedback';
import { useTheme } from '../../../../ui/theme';

export default function EditTextbookScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id?: string | string[] }>();
  const textbookId = firstParam(params.id);
  const [grade, setGrade] = useState<number | null>(null);
  const [semester, setSemester] = useState<number | null>(null);
  const [inlineError, setInlineError] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const loadedIdRef = useRef<string | null>(null);

  const load = useCallback(async () => {
    if (!textbookId) {
      setError('课本信息缺失，请返回重试');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const detail = await adminApi.textbooks.detail(textbookId);
      setGrade(detail.grade);
      setSemester(detail.semester);
      loadedIdRef.current = textbookId;
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [textbookId]);

  useFocusEffect(
    useCallback(() => {
      if (loadedIdRef.current !== textbookId) {
        void load();
      }
    }, [load, textbookId]),
  );

  const changeGrade = (value: number) => {
    setGrade(value);
    setInlineError('');
  };

  const changeSemester = (value: number) => {
    setSemester(value);
    setInlineError('');
  };

  const save = async () => {
    if (grade === null || semester === null) {
      toast('请选择年级和册次');
      return;
    }
    setInlineError('');
    setSaving(true);
    try {
      await adminApi.textbooks.update(textbookId, { grade, semester });
      toast('保存成功');
      router.back();
    } catch (err) {
      if (err instanceof ApiError && err.code === '15002') {
        setInlineError('该册课本已存在，换一个年级或册次试试');
      } else {
        toast(errorMessage(err));
      }
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    const confirmed = await confirm({
      title: '删除课本',
      message: '删除后学生将看不到这本课本，已产生的朗读记录仍会保留',
      confirmText: '删除',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    setDeleting(true);
    try {
      await adminApi.textbooks.remove(textbookId);
      router.replace('/admin/textbooks');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setDeleting(false);
    }
  };

  const header = <NavBar title="修改课本" onBack={() => router.back()} />;

  if (loading) {
    return (
      <Page header={header}>
        <LoadingBlock text="正在加载课本…" />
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
        <View testID="admin-textbook-save" style={styles.footer}>
          <PrimaryButton title="保存" onPress={save} loading={saving} disabled={deleting} block />
        </View>
      }
    >
      <TextbookForm
        grade={grade}
        semester={semester}
        onGradeChange={changeGrade}
        onSemesterChange={changeSemester}
        error={inlineError}
        disabled={busy}
      />

      <Card padding={tokens.spacing.page} style={styles.dangerCard}>
        <View testID="admin-textbook-delete">
          <DangerButton title="删除课本" onPress={remove} loading={deleting} disabled={saving} block />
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
    dangerCard: { marginTop: tokens.spacing.gap },
  });
}
