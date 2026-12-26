/**
 * 加入班级：手输邀请码、选择认领占位姓名或作为新同学加入，或按名称搜索班级提交入班申请。
 */
import { useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { classesApi } from '../../api/classes';
import { errorMessage } from '../../api/client';
import type { ClassSearchItem, JoinPreview, JoinRequest } from '../../api/types';
import {
  Card,
  Chip,
  NavBar,
  Page,
  PrimaryButton,
  SearchField,
  SectionHeader,
  Segmented,
  StatusTag,
  TextField,
} from '../../components/base';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';
import { formatDateTime } from '../../utils/format';

type JoinMode = 'invite' | 'search';

const MODE_OPTIONS: { value: JoinMode; label: string }[] = [
  { value: 'invite', label: '邀请码' },
  { value: 'search', label: '查找班级' },
];

/** 搜索结果状态标签文案与色调。 */
function searchStatusTag(
  status: ClassSearchItem['joinStatus'],
  selected: boolean,
): { label: string; tone: 'pending' | 'success' | 'neutral' | 'accent' } {
  if (status === 'PENDING') {
    return { label: '待老师同意', tone: 'pending' };
  }
  if (status === 'JOINED') {
    return { label: '已加入', tone: 'success' };
  }
  if (status === 'TEACHER') {
    return { label: '我是老师', tone: 'neutral' };
  }
  return selected
    ? { label: '已选择', tone: 'accent' }
    : { label: '可申请', tone: 'accent' };
}

export default function JoinClassScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [mode, setMode] = useState<JoinMode>('invite');

  const [inviteCode, setInviteCode] = useState('');
  const [preview, setPreview] = useState<JoinPreview | null>(null);
  const [displayName, setDisplayName] = useState('');
  const [claimedMemberId, setClaimedMemberId] = useState<string | null>(null);
  const [loadingPreview, setLoadingPreview] = useState(false);
  const [joining, setJoining] = useState(false);

  const [keyword, setKeyword] = useState('');
  const [results, setResults] = useState<ClassSearchItem[]>([]);
  const [searched, setSearched] = useState(false);
  const [searching, setSearching] = useState(false);
  const [selectedClass, setSelectedClass] = useState<ClassSearchItem | null>(null);
  const [applyName, setApplyName] = useState('');
  const [applying, setApplying] = useState(false);
  const [requests, setRequests] = useState<JoinRequest[]>([]);

  const loadMyRequests = useCallback(async () => {
    try {
      setRequests(await classesApi.myJoinRequests());
    } catch (err) {
      toast(errorMessage(err));
    }
  }, [toast]);

  const changeMode = (next: JoinMode) => {
    setMode(next);
    if (next === 'search') {
      void loadMyRequests();
    }
  };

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
      router.replace('/');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setJoining(false);
    }
  };

  const search = async () => {
    const trimmed = keyword.trim();
    if (!trimmed) {
      toast('请输入班级名称');
      return;
    }
    setSearching(true);
    try {
      const list = await classesApi.search(trimmed);
      setResults(list);
      setSearched(true);
      setSelectedClass(null);
      setApplyName('');
      void loadMyRequests();
    } catch (err) {
      setResults([]);
      setSearched(false);
      setSelectedClass(null);
      setApplyName('');
      toast(errorMessage(err));
    } finally {
      setSearching(false);
    }
  };

  const toggleSelectClass = (item: ClassSearchItem) => {
    if (item.joinStatus !== 'NONE') {
      return;
    }
    setSelectedClass((current) => (current?.id === item.id ? null : item));
  };

  const submitApply = async () => {
    if (!selectedClass) {
      toast('请选择要申请的班级');
      return;
    }
    const name = applyName.trim();
    if (!name) {
      toast('请填写姓名');
      return;
    }
    if (name.length > 20) {
      toast('姓名不能超过20个字');
      return;
    }
    const classId = selectedClass.id;
    setApplying(true);
    try {
      await classesApi.apply({ classId, displayName: name });
      toast('已提交申请，等待老师同意');
      setResults((current) =>
        current.map((item) =>
          item.id === classId ? { ...item, joinStatus: 'PENDING' as const } : item,
        ),
      );
      setSelectedClass(null);
      setApplyName('');
      await loadMyRequests();
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setApplying(false);
    }
  };

  const pendingRequests = requests.filter((item) => item.status === 0);

  return (
    <Page
      header={<NavBar title="加入班级" onBack={() => router.back()} />}
      footer={
        mode === 'invite' ? (
          <View style={styles.footer}>
            <PrimaryButton title="加入班级" onPress={() => void join()} loading={joining} block />
          </View>
        ) : selectedClass ? (
          <View style={styles.footer}>
            <PrimaryButton title="提交申请" onPress={() => void submitApply()} loading={applying} block />
          </View>
        ) : undefined
      }
    >
      <Segmented<JoinMode> options={MODE_OPTIONS} value={mode} onChange={changeMode} />

      {mode === 'invite' ? (
        <>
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
        </>
      ) : (
        <>
          <Card padding={16} style={styles.card}>
            <SearchField
              value={keyword}
              onChangeText={(text) => {
                setKeyword(text);
                setResults([]);
                setSearched(false);
                setSelectedClass(null);
                setApplyName('');
              }}
              placeholder="输入班级名称关键字"
              onSubmitEditing={() => void search()}
            />
            <PrimaryButton title="搜索班级" onPress={() => void search()} loading={searching} block />
          </Card>

          {pendingRequests.length > 0 ? (
            <>
              <SectionHeader title="我的申请" />
              <Card padding={2}>
                {pendingRequests.map((item) => (
                  <View key={item.id} style={styles.listRow}>
                    <View style={styles.listMain}>
                      <Text style={styles.itemName} numberOfLines={1}>
                        {item.className || '未命名班级'}
                      </Text>
                      {item.createdAt ? (
                        <Text style={styles.itemMeta}>
                          提交时间 {formatDateTime(item.createdAt)}
                        </Text>
                      ) : null}
                    </View>
                    <StatusTag tone="pending">待老师同意</StatusTag>
                  </View>
                ))}
              </Card>
            </>
          ) : null}

          {searched ? (
            <>
              <SectionHeader
                title={results.length > 0 ? `搜索结果（${results.length}）` : '搜索结果'}
              />
              {results.length === 0 ? (
                <Card padding={16}>
                  <Text style={styles.hint}>没有找到匹配的班级，换个关键字试试。</Text>
                </Card>
              ) : (
                <Card padding={2}>
                  {results.map((item) => {
                    const selectable = item.joinStatus === 'NONE';
                    const selected = selectable && selectedClass?.id === item.id;
                    const tag = searchStatusTag(item.joinStatus, selected);
                    const meta = [
                      item.teacherName ? `老师 ${item.teacherName}` : '',
                      `${item.memberCount} 人`,
                      `已加入 ${item.joinedCount}`,
                    ]
                      .filter(Boolean)
                      .join(' · ');
                    return (
                      <Pressable
                        key={item.id}
                        disabled={!selectable}
                        onPress={() => toggleSelectClass(item)}
                        style={({ pressed }) => [
                          styles.listRow,
                          selected && styles.listRowSelected,
                          pressed && selectable && styles.pressed,
                        ]}
                      >
                        <View style={styles.listMain}>
                          <Text style={styles.itemName} numberOfLines={1}>
                            {item.name}
                          </Text>
                          <Text style={styles.itemMeta} numberOfLines={1}>
                            {meta}
                          </Text>
                        </View>
                        <StatusTag tone={tag.tone}>{tag.label}</StatusTag>
                      </Pressable>
                    );
                  })}
                </Card>
              )}
            </>
          ) : null}

          {selectedClass ? (
            <>
              <SectionHeader title="申请加入" />
              <Card padding={16} style={styles.card}>
                <Text style={styles.selectedClass}>申请加入：{selectedClass.name}</Text>
                <TextField
                  label="我的姓名"
                  required
                  value={applyName}
                  onChangeText={setApplyName}
                  placeholder="请输入你的姓名（不超过20个字）"
                  maxLength={20}
                />
                <Text style={styles.hint}>提交后需老师同意才能加入</Text>
              </Card>
            </>
          ) : null}
        </>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 12 },
    label: { fontSize: 12, color: tokens.colors.fg3 },
    chips: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    hint: { fontSize: 12, lineHeight: 19, color: tokens.colors.fg2 },
    listRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 12,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    listRowSelected: { backgroundColor: tokens.colors.surface2 },
    pressed: { backgroundColor: tokens.colors.surface2 },
    listMain: { flex: 1, gap: 4 },
    itemName: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    itemMeta: { fontSize: 11, color: tokens.colors.fg3 },
    selectedClass: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    footer: {
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
  });
}
