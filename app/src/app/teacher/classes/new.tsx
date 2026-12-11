/**
 * 新建班级：只填写班级名称，保存后进入班级详情查看邀请码与二维码。
 */
import { useRouter } from 'expo-router';
import React, { useMemo, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { teacherApi } from '../../../api/teacher';
import { Card, NavBar, Page, PrimaryButton, TextField } from '../../../components/base';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';

export default function NewClassScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [name, setName] = useState('');
  const [saving, setSaving] = useState(false);

  const save = async () => {
    const value = name.trim();
    if (!value) {
      toast('请填写班级名称（不超过20个字）');
      return;
    }
    setSaving(true);
    try {
      const created = await teacherApi.classes.create(value);
      toast('班级已创建');
      router.replace(`/teacher/classes/${created.id}`);
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Page
      header={<NavBar title="新建班级" onBack={() => router.back()} />}
      footer={
        <View style={styles.footer}>
          <PrimaryButton title="保存并生成邀请码" onPress={() => void save()} loading={saving} block />
        </View>
      }
    >
      <Card padding={16} style={styles.card}>
        <TextField
          label="班级名称"
          required
          value={name}
          onChangeText={setName}
          placeholder="例如：周日下午班"
          maxLength={20}
          hint={`${name.length}/20`}
        />
        <Text style={styles.hint}>保存后自动生成邀请码和二维码，发给学生即可加入。</Text>
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 12 },
    hint: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg3 },
    footer: {
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
  });
}
