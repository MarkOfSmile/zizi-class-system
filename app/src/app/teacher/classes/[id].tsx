/**
 * 老师班级详情：邀请码/二维码、名单管理、发布作业、周汇总与删班。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, Modal, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { teacherApi } from '../../../api/teacher';
import type { ClassDetail, ClassMember, HomeworkEditDetail } from '../../../api/types';
import {
  Card,
  DangerButton,
  ErrorState,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
  SectionHeader,
  StatusTag,
  TextField,
} from '../../../components/base';
import { InviteCodeCard } from '../../../components/class/InviteCodeCard';
import { MemberRow } from '../../../components/class/MemberRow';
import { useConfirm, useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import { formatDateTime } from '../../../utils/format';

interface EditState {
  type: 'class' | 'member';
  memberId?: string;
  value: string;
}

export default function TeacherClassDetailScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const classId = typeof params.id === 'string' ? params.id : '';
  const [detail, setDetail] = useState<ClassDetail | null>(null);
  const [homeworks, setHomeworks] = useState<HomeworkEditDetail[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [adding, setAdding] = useState(false);
  const [newMemberName, setNewMemberName] = useState('');
  const [savingMember, setSavingMember] = useState(false);
  const [edit, setEdit] = useState<EditState | null>(null);
  const [savingEdit, setSavingEdit] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [classDetail, homeworkPage] = await Promise.all([
        teacherApi.classes.detail(classId),
        teacherApi.homeworks.listByClass(classId, 1, 20),
      ]);
      setDetail(classDetail);
      setHomeworks(homeworkPage.records);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [classId]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  const addMember = async () => {
    const name = newMemberName.trim();
    if (!name) {
      toast('请填写学生姓名（不超过20个字）');
      return;
    }
    setSavingMember(true);
    try {
      await teacherApi.members.add(classId, name);
      setNewMemberName('');
      setAdding(false);
      await load();
      toast('已添加待加入学生');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSavingMember(false);
    }
  };

  const removeMember = async (member: ClassMember) => {
    const confirmed = await confirm({
      title: '移出学生',
      message: '移出后该学生将看不到本班作业，本周汇总也不再显示该学生。',
      confirmText: '移出',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    try {
      await teacherApi.members.remove(classId, member.id);
      await load();
      toast('已移出');
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  const saveEdit = async () => {
    if (!edit) {
      return;
    }
    const value = edit.value.trim();
    if (!value) {
      toast('请填写名称（不超过20个字）');
      return;
    }
    setSavingEdit(true);
    try {
      if (edit.type === 'class') {
        await teacherApi.classes.rename(classId, value);
      } else if (edit.memberId) {
        await teacherApi.members.rename(classId, edit.memberId, value);
      }
      setEdit(null);
      await load();
      toast('已保存');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSavingEdit(false);
    }
  };

  const regenerate = async () => {
    const confirmed = await confirm({
      title: '重新生成邀请码',
      message: '重新生成后旧邀请码立即失效，已加入的学生不受影响。',
      confirmText: '重新生成',
    });
    if (!confirmed) {
      return;
    }
    try {
      const updated = await teacherApi.classes.regenerateInviteCode(classId);
      setDetail((current) => (current ? { ...current, inviteCode: updated.inviteCode } : current));
      toast('邀请码已更新');
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  const removeClass = async () => {
    const confirmed = await confirm({
      title: '删除班级',
      message: '删除后班级、作业和周汇总将从老师端消失，学生也会被移出班级。',
      confirmText: '删除',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    try {
      await teacherApi.classes.remove(classId);
      toast('班级已删除');
      router.replace('/teacher/classes');
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  if (loading) {
    return (
      <Page header={<NavBar title="班级详情" onBack={() => router.back()} />}>
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      </Page>
    );
  }

  if (error || !detail) {
    return (
      <Page header={<NavBar title="班级详情" onBack={() => router.back()} />}>
        <ErrorState message={error || '班级加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  return (
    <Page
      header={
        <NavBar
          title={detail.name}
          subtitle={`${detail.memberCount} 人 · 已加入 ${detail.joinedCount}`}
          onBack={() => router.back()}
          rightText="改名"
          onRight={() => setEdit({ type: 'class', value: detail.name })}
        />
      }
    >
      <View style={styles.actionRow}>
        <SecondaryButton
          title="发布作业"
          onPress={() => router.push(`/teacher/homeworks/edit?classId=${classId}`)}
          style={styles.actionButton}
        />
        <SecondaryButton
          title="周汇总"
          onPress={() => router.push(`/teacher/classes/${classId}/summary`)}
          style={styles.actionButton}
        />
      </View>

      <InviteCodeCard className={detail.name} inviteCode={detail.inviteCode} />

      <SectionHeader title="已发布作业" />
      <Card padding={2}>
        {homeworks.length === 0 ? (
          <Text style={styles.emptyText}>还没有发布作业，点上方「发布作业」开始。</Text>
        ) : (
          homeworks.map((homework) => (
            <Pressable
              key={homework.id}
              onPress={() => router.push(`/teacher/homeworks/edit?homeworkId=${homework.id}`)}
              style={({ pressed }) => [styles.homeworkRow, pressed && styles.homeworkPressed]}
            >
              <View style={styles.homeworkMain}>
                <Text style={styles.homeworkTitle} numberOfLines={1}>
                  {homework.title}
                </Text>
                <Text style={styles.homeworkMeta}>
                  {formatDateTime(homework.publishedAt)} · {homework.lessons.length} 篇课文
                </Text>
              </View>
              <Text style={styles.link}>编辑</Text>
            </Pressable>
          ))
        )}
      </Card>

      <SectionHeader
        title="学生名单"
        rightNode={
          <Pressable onPress={() => setAdding((current) => !current)} hitSlop={8}>
            <Text style={styles.link}>{adding ? '取消' : '添加学生'}</Text>
          </Pressable>
        }
      />
      {adding ? (
        <Card padding={12} style={styles.addCard}>
          <TextField
            label="学生姓名"
            value={newMemberName}
            onChangeText={setNewMemberName}
            placeholder="预录姓名，学生加入时可认领"
            maxLength={20}
          />
          <PrimaryButton title="添加" onPress={() => void addMember()} loading={savingMember} block />
        </Card>
      ) : null}
      <Card padding={2}>
        {detail.members.length === 0 ? (
          <Text style={styles.emptyText}>还没有学生，点右上「添加学生」预录姓名，或直接分享邀请码。</Text>
        ) : (
          detail.members.map((member) => (
            <MemberRow
              key={member.id}
              member={member}
              actions
              onRename={() => setEdit({ type: 'member', memberId: member.id, value: member.displayName })}
              onRemove={() => void removeMember(member)}
            />
          ))
        )}
      </Card>

      <SectionHeader title="班级设置" />
      <Card padding={16} style={styles.settings}>
        <SecondaryButton title="重新生成邀请码" onPress={() => void regenerate()} block />
        <DangerButton title="删除班级" onPress={() => void removeClass()} block />
        {detail.latestSummaryStatus !== null && detail.latestSummaryStatus !== undefined ? (
          <StatusTag tone={detail.latestSummaryStatus === 1 ? 'success' : 'pending'}>
            最近汇总{detail.latestSummaryStatus === 1 ? '已定稿' : '更新中'}
          </StatusTag>
        ) : null}
      </Card>

      <Modal visible={edit !== null} transparent animationType="fade" onRequestClose={() => setEdit(null)}>
        <View style={styles.mask}>
          <View style={styles.dialog}>
            <Text style={styles.dialogTitle}>{edit?.type === 'class' ? '修改班级名称' : '修改学生姓名'}</Text>
            <TextField
              value={edit?.value ?? ''}
              onChangeText={(value) => setEdit((current) => (current ? { ...current, value } : current))}
              maxLength={20}
              autoFocus
            />
            <View style={styles.dialogButtons}>
              <SecondaryButton title="取消" onPress={() => setEdit(null)} style={styles.dialogButton} />
              <PrimaryButton
                title="保存"
                onPress={() => void saveEdit()}
                loading={savingEdit}
                style={styles.dialogButton}
              />
            </View>
          </View>
        </View>
      </Modal>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { alignItems: 'center', paddingVertical: 60 },
    actionRow: { flexDirection: 'row', gap: 10 },
    actionButton: { flex: 1 },
    link: { fontSize: 12, fontWeight: '600', color: tokens.colors.accent },
    addCard: { gap: 10 },
    emptyText: { padding: 16, fontSize: 12, lineHeight: 19, color: tokens.colors.fg3 },
    homeworkRow: {
      minHeight: 56,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    homeworkPressed: { backgroundColor: tokens.colors.surface2 },
    homeworkMain: { flex: 1, gap: 3 },
    homeworkTitle: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    homeworkMeta: { fontSize: 10.5, color: tokens.colors.fg3 },
    settings: { gap: 10 },
    mask: {
      flex: 1,
      backgroundColor: tokens.colors.scrim,
      alignItems: 'center',
      justifyContent: 'center',
      paddingHorizontal: 34,
    },
    dialog: {
      width: '100%',
      maxWidth: 320,
      gap: 14,
      backgroundColor: tokens.colors.surface2,
      borderRadius: tokens.radius.dialog,
      padding: 20,
    },
    dialogTitle: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg, textAlign: 'center' },
    dialogButtons: { flexDirection: 'row', gap: 9 },
    dialogButton: { flex: 1 },
  });
}
