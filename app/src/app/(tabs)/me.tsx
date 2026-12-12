/**
 * 我的：账号资料、班级与待批改入口、朗读记录、外观模式与退出登录。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../api/client';
import { teacherApi } from '../../api/teacher';
import {
  Avatar,
  Card,
  DangerButton,
  IconTile,
  NavBar,
  Page,
  SecondaryButton,
  SectionHeader,
  Segmented,
  StatusTag,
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
  const [pendingGrading, setPendingGrading] = useState(0);

  useFocusEffect(
    useCallback(() => {
      if (profile?.teacher !== true) {
        setPendingGrading(0);
        return undefined;
      }
      let active = true;
      teacherApi.grading.pendingCount()
        .then((result) => {
          if (active) {
            setPendingGrading(Number(result.count) || 0);
          }
        })
        .catch(() => {
          if (active) {
            setPendingGrading(0);
          }
        });
      return () => {
        active = false;
      };
    }, [profile?.teacher]),
  );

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

      <SectionHeader title="学习" />
      <Card>
        <Pressable
          testID="me-classes-entry"
          onPress={() => router.push('/classes')}
          style={({ pressed }) => [styles.entryRow, pressed && styles.entryRowPressed]}
        >
          <IconTile icon="users" tone="blue" size={36} iconSize={20} />
          <View style={styles.entryMain}>
            <Text style={styles.entryTitle}>我的班级</Text>
            <Text style={styles.entrySubtitle}>查看班级作业与完成进度</Text>
          </View>
          <Text style={styles.chev}>›</Text>
        </Pressable>
        <Pressable
          testID="me-records-entry"
          onPress={() => router.push('/records')}
          style={({ pressed }) => [styles.entryRow, pressed && styles.entryRowPressed]}
        >
          <IconTile icon="wave" tone="accent" size={36} iconSize={20} />
          <View style={styles.entryMain}>
            <Text style={styles.entryTitle}>我的朗读记录</Text>
            <Text style={styles.entrySubtitle}>看看每篇课文练得怎么样</Text>
          </View>
          <Text style={styles.chev}>›</Text>
        </Pressable>
      </Card>

      {profile?.teacher === true ? (
        <>
          <SectionHeader title="教学" />
          <Card>
            <Pressable
              testID="me-grading-entry"
              onPress={() => router.push('/teacher/grading')}
              style={({ pressed }) => [styles.entryRow, pressed && styles.entryRowPressed]}
            >
              <IconTile icon="image" tone="blue" size={36} iconSize={20} />
              <View style={styles.entryMain}>
                <Text style={styles.entryTitle}>待批改作业</Text>
                <Text style={styles.entrySubtitle}>查看学生书写照片并批改</Text>
              </View>
              <StatusTag tone={pendingGrading > 0 ? 'pending' : 'neutral'}>
                {pendingGrading > 0 ? `${pendingGrading} 份` : '暂无'}
              </StatusTag>
              <Text style={styles.chev}>›</Text>
            </Pressable>
            <Pressable
              testID="me-teacher-entry"
              onPress={() => router.push('/teacher/classes')}
              style={({ pressed }) => [styles.entryRow, pressed && styles.entryRowPressed]}
            >
              <IconTile icon="layout" tone="accent" size={36} iconSize={20} />
              <View style={styles.entryMain}>
                <Text style={styles.entryTitle}>班级管理</Text>
                <Text style={styles.entrySubtitle}>建班、发布作业、查看周汇总</Text>
              </View>
              <StatusTag tone="accent">仅老师</StatusTag>
              <Text style={styles.chev}>›</Text>
            </Pressable>
          </Card>
        </>
      ) : null}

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

      <Text style={styles.footer}>zizi英语 · 手机号首次登录自动创建账号</Text>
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
    entryRow: {
      minHeight: 64,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
      paddingHorizontal: 16,
      paddingVertical: 12,
    },
    entryRowPressed: { backgroundColor: tokens.colors.surface2 },
    entryMain: { flex: 1, gap: 4 },
    entryTitle: { fontSize: 15, fontWeight: '600', color: tokens.colors.fg },
    entrySubtitle: { fontSize: 12, color: tokens.colors.fg3 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
    actions: { gap: 12 },
    footer: { textAlign: 'center', fontSize: 11, color: tokens.colors.fg3, marginTop: 4 },
  });
}
