/**
 * 新建课本：选择年级与册次，名称自动生成。
 */
import { useRouter } from 'expo-router';
import React, { useMemo, useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { ApiError, errorMessage } from '../../../api/client';
import { adminApi } from '../../../api/admin';
import { NavBar, Page, PrimaryButton } from '../../../components/base';
import { TextbookForm } from '../../../components/admin/TextbookForm';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';

export default function NewTextbookScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [grade, setGrade] = useState<number | null>(null);
  const [semester, setSemester] = useState<number | null>(null);
  const [inlineError, setInlineError] = useState('');
  const [saving, setSaving] = useState(false);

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
      await adminApi.textbooks.create({ grade, semester });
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

  return (
    <Page
      header={<NavBar title="新建课本" onBack={() => router.back()} />}
      footer={
        <View testID="admin-textbook-save" style={styles.footer}>
          <PrimaryButton title="保存" onPress={save} loading={saving} block />
        </View>
      }
    >
      <TextbookForm
        grade={grade}
        semester={semester}
        onGradeChange={changeGrade}
        onSemesterChange={changeSemester}
        error={inlineError}
        disabled={saving}
      />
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
  });
}
