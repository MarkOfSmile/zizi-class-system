/**
 * 我的：账号资料、外观模式与退出登录。
 */
import { useRouter } from 'expo-router';
import React, { useMemo } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../api/client';
import {
  Avatar,
  Card,
  DangerButton,
  NavBar,
  Page,
  SecondaryButton,
  SectionHeader,
  Segmented,
} from '../../components/base';
import { useSession } from '../../session/SessionProvider';
import { useConfirm, useToast } from '../../ui/feedback';
import { useTheme, type ThemeMode } from '../../ui/theme';

export default function MeScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { session, signOut, refreshProfile } = useSession();
  const { tokens, mode, setMode } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const profile = session?.profile;

  const onRefresh = async () => {
    try {
      await refreshProfile();
      toast('资料已刷新');
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  const onSignOut = async () => {
    const confirmed = await confirm({
      title: '退出登录',
      message: '退出后需要重新登录才能查看笔记。',
      confirmText: '退出',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    await signOut();
    router.replace('/login');
  };

  return (
    <Page header={<NavBar title="我的" />}>
      <Card padding={18} style={styles.profileCard}>
        <Avatar name={profile?.nickname} size={56} me />
        <View style={styles.profileInfo}>
          <Text style={styles.nickname}>{profile?.nickname || '未设置昵称'}</Text>
          <Text style={styles.phone}>{profile?.phone || ''}</Text>
          <Text style={styles.identity}>ID {profile?.id || '-'}</Text>
        </View>
      </Card>

      <SectionHeader title="外观" />
      <Card padding={16}>
        <Segmented<ThemeMode>
          options={[
            { value: 'system', label: '跟随系统' },
            { value: 'light', label: '浅色' },
            { value: 'dark', label: '深色' },
          ]}
          value={mode}
          onChange={setMode}
        />
      </Card>

      <SectionHeader title="账号" />
      <Card padding={16} style={styles.actions}>
        <SecondaryButton title="刷新资料" onPress={onRefresh} block />
        <DangerButton title="退出登录" onPress={onSignOut} block />
      </Card>

      <Text style={styles.footer}>班级小管家 · 手机号首次登录自动创建账号</Text>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    profileCard: { flexDirection: 'row', alignItems: 'center', gap: 14 },
    profileInfo: { flex: 1, gap: 4 },
    nickname: { fontSize: 17, fontWeight: '600', color: tokens.colors.fg },
    phone: { fontSize: 13, color: tokens.colors.fg2 },
    identity: { fontSize: 11, color: tokens.colors.fg3 },
    actions: { gap: 12 },
    footer: { textAlign: 'center', fontSize: 11, color: tokens.colors.fg3, marginTop: 4 },
  });
}
