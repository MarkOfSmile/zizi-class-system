/**
 * 加入班级：手输邀请码、选择认领占位姓名或作为新同学加入。
 */
import { useRouter } from 'expo-router';
import React, { useMemo, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { classesApi } from '../../api/classes';
import { errorMessage } from '../../api/client';
import type { JoinPreview } from '../../api/types';
import {
  Card,
  Chip,
  NavBar,
  Page,
  PrimaryButton,
  SectionHeader,
  TextField,
} from '../../components/base';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

export default function JoinClassScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [inviteCode, setInviteCode] = useState('');
  const [preview, setPreview] = useState<JoinPreview | null>(null);
  const [displayName, setDisplayName] = useState('');
  const [claimedMemberId, setClaimedMemberId] = useState<string | null>(null);
  const [loadingPreview, setLoadingPreview] = useState(false);
  const [joining, setJoining] = useState(false);

  const loadPreview = async () => {
    const code = inviteCode.trim();
    if (!code) {
      toast('请输入邀请码');
      return;
    }
    setLoadingPreview(true);
    try {
      const result = await classesApi.preview(code);
      setPreview(result);
      setClaimedMemberId(null);
      setDisplayName('');
    } catch (err) {
      setPreview(null);
      toast(errorMessage(err));
    } finally {
      setLoadingPreview(false);
    }
  };

  const selectPlaceholder = (memberId: string, name: string) => {
    if (claimedMemberId === memberId) {
      setClaimedMemberId(null);
      setDisplayName('');
      return;
    }
    setClaimedMemberId(memberId);
    setDisplayName(name);
  };

  const join = async () => {
    if (!preview) {
      toast('请先查询班级');
      return;
    }
    if (!claimedMemberId && !displayName.trim()) {
      toast('请填写姓名');
      return;
    }
    setJoining(true);
    try {
      const result = await classesApi.join({
        inviteCode: inviteCode.trim(),
        displayName: displayName.trim() || undefined,
        claimedMemberId: claimedMemberId ?? undefined,
      });
      toast(`已加入${result.className}`);
      router.replace(`/classes/${result.classId}`);
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setJoining(false);
    }
  };

  return (
    <Page
      header={<NavBar title="加入班级" onBack={() => router.back()} />}
      footer={
        <View style={styles.footer}>
          <PrimaryButton title="加入班级" onPress={() => void join()} loading={joining} block />
        </View>
      }
    >
      <Card padding={16} style={styles.card}>
        <TextField
          label="邀请码"
          required
          value={inviteCode}
          onChangeText={(text) => {
            setInviteCode(text);
            setPreview(null);
          }}
          placeholder="请输入老师提供的 8 位邀请码"
          autoCapitalize="characters"
          autoCorrect={false}
          maxLength={16}
        />
        <PrimaryButton title="查询班级" onPress={() => void loadPreview()} loading={loadingPreview} block />
      </Card>

      {preview ? (
        <>
          <SectionHeader title={preview.className} />
          <Card padding={16} style={styles.card}>
            {preview.placeholders.length > 0 ? (
              <>
                <Text style={styles.label}>我是名单里的（点选认领）</Text>
                <View style={styles.chips}>
                  {preview.placeholders.map((member) => (
                    <Chip
                      key={member.id}
                      label={member.displayName}
                      active={claimedMemberId === member.id}
                      onPress={() => selectPlaceholder(member.id, member.displayName)}
                    />
                  ))}
                </View>
              </>
            ) : (
              <Text style={styles.hint}>老师还没有预录姓名，直接填写你的姓名加入即可。</Text>
            )}
            <TextField
              label={claimedMemberId ? '确认姓名' : '我的姓名'}
              required={!claimedMemberId}
              value={displayName}
              onChangeText={setDisplayName}
              placeholder="请输入你的姓名（不超过20个字）"
              maxLength={20}
            />
          </Card>
        </>
      ) : null}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 12 },
    label: { fontSize: 12, color: tokens.colors.fg3 },
    chips: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    hint: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg2 },
    footer: {
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
  });
}
