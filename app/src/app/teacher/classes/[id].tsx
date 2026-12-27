/**
 * 老师班级详情：优先展示入班申请与作业、学生名单，邀请码通过按钮弹层查看，附班级教师与设置。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, Modal, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { teacherApi } from '../../../api/teacher';
import type {
  ClassAssignmentSummary,
  ClassDetail,
  ClassMember,
  ClassTeacher,
  JoinRequest,
} from '../../../api/types';
import {
  BottomSheet,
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
  const [assignments, setAssignments] = useState<ClassAssignmentSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [addMode, setAddMode] = useState<'phone' | 'placeholder' | null>(null);
  const [newMemberName, setNewMemberName] = useState('');
  const [newPhone, setNewPhone] = useState('');
  const [newStudentName, setNewStudentName] = useState('');
  const [savingMember, setSavingMember] = useState(false);
  const [edit, setEdit] = useState<EditState | null>(null);
  const [savingEdit, setSavingEdit] = useState(false);
  const [memberAction, setMemberAction] = useState<ClassMember | null>(null);
  const [inviteOpen, setInviteOpen] = useState(false);
  const [reviewing, setReviewing] = useState<{
    id: string;
    action: 'approve' | 'reject';
  } | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [classDetail, assignmentList] = await Promise.all([
        teacherApi.classes.detail(classId),
        teacherApi.assignments.listByClass(classId),
      ]);
      setDetail(classDetail);
      setAssignments(assignmentList);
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
      setAddMode(null);
      await load();
      toast('已添加待加入学生');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSavingMember(false);
    }
  };

  const addMemberByPhone = async () => {
    const phone = newPhone.trim();
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      toast('请输入正确的手机号');
      return;
    }
    setSavingMember(true);
    try {
      const result = await teacherApi.members.addByPhone(classId, phone, newStudentName.trim() || undefined);
      setNewPhone('');
      setNewStudentName('');
      setAddMode(null);
      await load();
      toast(result.type === 'teacher' ? '已添加班级教师' : '已添加学生');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSavingMember(false);
    }
  };

  const approveJoinRequest = async (request: JoinRequest) => {
    setReviewing({ id: request.id, action: 'approve' });
    try {
      await teacherApi.classes.approveJoinRequest(classId, request.id);
      await load();
      toast('已同意入班申请');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setReviewing(null);
    }
  };

  const rejectJoinRequest = async (request: JoinRequest) => {
    const confirmed = await confirm({
      title: '拒绝入班申请',
      message: `确定拒绝「${request.displayName}」的入班申请吗？`,
      confirmText: '拒绝',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    setReviewing({ id: request.id, action: 'reject' });
    try {
      await teacherApi.classes.rejectJoinRequest(classId, request.id);
      await load();
      toast('已拒绝入班申请');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setReviewing(null);
    }
  };

  const removeTeacher = async (teacher: ClassTeacher) => {
    const confirmed = await confirm({
      title: '移出教师',
      message: '移出后该教师将无法查看本班作业和报告。',
      confirmText: '移出',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    try {
      await teacherApi.teachers.remove(classId, teacher.userId);
      await load();
      toast('已移出教师');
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

  const removeMember = async (member: ClassMember) => {
    setMemberAction(null);
    const confirmed = await confirm({
      title: '移出学生',
      message: '移出后该学生看不到本班作业，班级进度也不再显示该学生。',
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
      message: '删除后班级、作业入口和学生名单都会消失；已发布作业的历史记录保留。',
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

  const joinRequests = detail.joinRequests ?? [];
  const textbooks = detail.textbooks ?? [];

  return (
    <Page
      header={
        <NavBar
          title={detail.name}
          subtitle={`${detail.memberCount} 人 · 已加入 ${detail.joinedCount} · 作业 ${detail.assignmentCount} · ${detail.pendingCount} 人待完成`}
          onBack={() => router.back()}
          rightText={detail.owner ? '改名' : undefined}
          onRight={detail.owner ? () => setEdit({ type: 'class', value: detail.name }) : undefined}
        />
      }
    >
      <View style={styles.actionRow}>
        {detail.owner ? (
          <SecondaryButton
            title="发布作业"
            onPress={() => router.push(`/teacher/homeworks/edit?classId=${classId}`)}
            style={styles.actionButton}
          />
        ) : null}
        <SecondaryButton
          title="邀请码"
          onPress={() => setInviteOpen(true)}
          style={styles.actionButton}
        />
        <SecondaryButton
          title="周汇总"
          onPress={() => router.push(`/teacher/classes/${classId}/summary`)}
          style={styles.actionButton}
        />
      </View>

      {joinRequests.length > 0 ? (
        <>
          <SectionHeader title={`入班申请（${joinRequests.length}）`} />
          <Card padding={2}>
            {joinRequests.map((request) => {
              const busy = reviewing?.id === request.id;
              const actionsDisabled = reviewing !== null;
              const contact = [
                request.nickname ? `昵称：${request.nickname}` : '',
                request.phone ? `手机：${request.phone}` : '',
              ]
                .filter(Boolean)
                .join(' · ');
              return (
                <View key={request.id} style={styles.requestRow}>
                  <View style={styles.requestMain}>
                    <Text style={styles.requestName} numberOfLines={1}>
                      {request.displayName}
                    </Text>
                    {contact ? (
                      <Text style={styles.requestMeta} numberOfLines={1}>
                        {contact}
                      </Text>
                    ) : null}
                    {request.createdAt ? (
                      <Text style={styles.hint}>
                        申请时间 {formatDateTime(request.createdAt)}
                      </Text>
                    ) : null}
                  </View>
                  {detail.owner ? (
                    <View style={styles.requestActions}>
                      <SecondaryButton
                        title="拒绝"
                        compact
                        onPress={() => void rejectJoinRequest(request)}
                        disabled={actionsDisabled}
                        loading={busy && reviewing?.action === 'reject'}
                      />
                      <PrimaryButton
                        title="同意"
                        compact
                        onPress={() => void approveJoinRequest(request)}
                        disabled={actionsDisabled}
                        loading={busy && reviewing?.action === 'approve'}
                      />
                    </View>
                  ) : (
                    <StatusTag tone="pending">待处理</StatusTag>
                  )}
                </View>
              );
            })}
          </Card>
        </>
      ) : null}

      <SectionHeader title="班级课本" />
      {textbooks.length === 0 ? (
        <Card padding={16}>
          <Text style={styles.hint}>管理员还没有给本班导入课本。</Text>
        </Card>
      ) : (
        <Card padding={2}>
          {textbooks.map((book) => (
            <Pressable
              key={book.id}
              onPress={() => router.push(`/textbooks/${book.id}`)}
              style={({ pressed }) => [styles.bookRow, pressed && styles.pressed]}
            >
              <View style={styles.bookMain}>
                <Text style={styles.bookName} numberOfLines={1}>
                  {book.name}
                </Text>
                <Text style={styles.hint}>
                  {book.unitCount} 个单元 · {book.lessonCount} 篇课文
                </Text>
              </View>
              <Text style={styles.chev}>›</Text>
            </Pressable>
          ))}
        </Card>
      )}

      <SectionHeader title="本班作业" />
      {assignments.length === 0 ? (
        <Card padding={16}>
          <Text style={styles.hint}>还没有发布作业。{detail.owner ? '点上方「发布作业」开始布置。' : ''}</Text>
        </Card>
      ) : (
        <Card padding={2}>
          {assignments.map((item) => (
            <Pressable
              key={item.id}
              onPress={() => router.push(`/teacher/classes/${classId}/assignments/${item.id}`)}
              style={({ pressed }) => [styles.assignmentRow, pressed && styles.pressed]}
            >
              <View style={styles.assignmentMain}>
                <View style={styles.assignmentHead}>
                  <Text style={styles.assignmentTitle} numberOfLines={1}>{item.title}</Text>
                  {item.tags.length > 0 ? (
                    <StatusTag tone="neutral">{item.tags.join(' / ')}</StatusTag>
                  ) : null}
                </View>
                <Text style={styles.assignmentMeta} numberOfLines={1}>
                  读 {item.readCompletedCount}/{item.studentCount} · 背 {item.reciteCompletedCount}/{item.studentCount}
                  {' · '}其它 {item.otherSubmittedCount}/{item.studentCount}
                </Text>
                <Text style={styles.hint}>发布 {formatDateTime(item.publishedAt)} · 截止 {formatDateTime(item.dueAt)}</Text>
              </View>
              {detail.owner ? (
                <Pressable
                  onPress={() => router.push(`/teacher/homeworks/edit?homeworkId=${item.id}`)}
                  hitSlop={8}
                >
                  <Text style={styles.link}>编辑</Text>
                </Pressable>
              ) : null}
              <Text style={styles.chev}>›</Text>
            </Pressable>
          ))}
        </Card>
      )}

      <SectionHeader
        title={`学生名单（${detail.joinedCount}/${detail.memberCount}）`}
        rightNode={
          detail.owner ? (
            <Pressable onPress={() => setAddMode((current) => (current ? null : 'phone'))} hitSlop={8}>
              <Text style={styles.link}>{addMode ? '取消' : '添加成员'}</Text>
            </Pressable>
          ) : undefined
        }
      />
      {addMode ? (
        <Card padding={12} style={styles.addCard}>
          <View style={styles.modeRow}>
            <Pressable onPress={() => setAddMode('phone')} hitSlop={6}>
              <Text style={[styles.modeText, addMode === 'phone' && styles.modeTextActive]}>手机号添加</Text>
            </Pressable>
            <Pressable onPress={() => setAddMode('placeholder')} hitSlop={6}>
              <Text style={[styles.modeText, addMode === 'placeholder' && styles.modeTextActive]}>预录学生姓名</Text>
            </Pressable>
          </View>
          {addMode === 'phone' ? (
            <>
              <TextField
                label="手机号"
                value={newPhone}
                onChangeText={setNewPhone}
                placeholder="输入教师或学生手机号"
                keyboardType="phone-pad"
                maxLength={11}
              />
              <TextField
                label="学生姓名（可选）"
                value={newStudentName}
                onChangeText={setNewStudentName}
                placeholder="不填则使用用户昵称"
                maxLength={20}
              />
              <Text style={styles.hint}>教师账号自动加入为班级教师，普通账号直接加入为学生。</Text>
              <PrimaryButton title="添加成员" onPress={() => void addMemberByPhone()} loading={savingMember} block />
            </>
          ) : (
            <>
              <TextField
                label="学生姓名"
                value={newMemberName}
                onChangeText={setNewMemberName}
                placeholder="预录姓名，学生加入时可认领"
                maxLength={20}
              />
              <PrimaryButton title="添加待加入学生" onPress={() => void addMember()} loading={savingMember} block />
            </>
          )}
        </Card>
      ) : null}
      <Card padding={2}>
        {detail.members.length === 0 ? (
          <Text style={[styles.hint, styles.emptyMember]}>还没有学生，点上方「邀请码」发给学生吧。</Text>
        ) : (
          detail.members.map((member) => (
            <MemberRow
              key={member.id}
              member={member}
              onPress={() => router.push(`/teacher/classes/${classId}/members/${member.id}`)}
              onMore={detail.owner ? () => setMemberAction(member) : undefined}
            />
          ))
        )}
      </Card>

      <SectionHeader title="班级教师" />
      <Card padding={2}>
        {detail.teachers.map((teacher) => (
          <View key={teacher.userId} style={styles.teacherRow}>
            <View style={styles.teacherMain}>
              <View style={styles.teacherNameRow}>
                <Text style={styles.teacherName}>{teacher.displayName}</Text>
                <StatusTag tone={teacher.owner ? 'accent' : 'success'}>
                  {teacher.owner ? '创建者' : '教师'}
                </StatusTag>
              </View>
              <Text style={styles.teacherPhone}>{teacher.phone}</Text>
            </View>
            {detail.owner && !teacher.owner ? (
              <Pressable onPress={() => void removeTeacher(teacher)} hitSlop={8}>
                <Text style={styles.dangerLink}>移出</Text>
              </Pressable>
            ) : null}
          </View>
        ))}
      </Card>

      {detail.owner ? (
        <>
          <SectionHeader title="班级设置" />
          <Card padding={14} style={styles.settings}>
            <SecondaryButton title="重新生成邀请码" onPress={() => void regenerate()} block />
            <DangerButton title="删除班级" onPress={() => void removeClass()} block />
          </Card>
        </>
      ) : null}

      <Modal visible={edit !== null} transparent animationType="fade" onRequestClose={() => setEdit(null)}>
        <View style={styles.mask}>
          <View style={styles.dialog}>
            <Text style={styles.dialogTitle}>{edit?.type === 'class' ? '修改班级名称' : '修改学生姓名'}</Text>
            <TextField
              value={edit?.value ?? ''}
              onChangeText={(value) => setEdit((current) => (current ? { ...current, value } : current))}
              placeholder="不超过20个字"
              maxLength={20}
            />
            <View style={styles.dialogActions}>
              <SecondaryButton title="取消" onPress={() => setEdit(null)} style={styles.dialogButton} />
              <PrimaryButton title="保存" onPress={() => void saveEdit()} loading={savingEdit} style={styles.dialogButton} />
            </View>
          </View>
        </View>
      </Modal>

      <BottomSheet visible={inviteOpen} title="班级邀请码" onClose={() => setInviteOpen(false)}>
        <InviteCodeCard className={detail.name} inviteCode={detail.inviteCode} />
      </BottomSheet>

      <BottomSheet
        visible={memberAction != null}
        title={memberAction ? `${memberAction.displayName} · 成员操作` : '成员操作'}
        onClose={() => setMemberAction(null)}
      >
        {memberAction ? (
          <View style={styles.memberActions}>
            <PrimaryButton
              title="修改姓名"
              onPress={() => {
                const target = memberAction;
                setMemberAction(null);
                setEdit({ type: 'member', memberId: target.id, value: target.displayName });
              }}
              block
            />
            <DangerButton title="移出班级" onPress={() => void removeMember(memberAction)} block />
          </View>
        ) : null}
      </BottomSheet>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', minHeight: 160 },
    actionRow: { flexDirection: 'row', gap: 10, paddingBottom: 10 },
    actionButton: { flex: 1 },
    requestRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    requestMain: { flex: 1, gap: 3 },
    requestName: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    requestMeta: { fontSize: 11, color: tokens.colors.fg2 },
    requestActions: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    bookRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 12,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    bookMain: { flex: 1, gap: 3 },
    bookName: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    assignmentRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    pressed: { backgroundColor: tokens.colors.surface2 },
    assignmentMain: { flex: 1, gap: 3 },
    assignmentHead: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    assignmentTitle: { flex: 1, fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    assignmentMeta: { fontSize: 12, color: tokens.colors.fg2 },
    hint: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    link: { fontSize: 12, fontWeight: '600', color: tokens.colors.accent },
    dangerLink: { fontSize: 12, fontWeight: '600', color: tokens.colors.danger },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
    addCard: { gap: 10, marginBottom: 8 },
    modeRow: { flexDirection: 'row', gap: 16 },
    modeText: { fontSize: 12, color: tokens.colors.fg3 },
    modeTextActive: { color: tokens.colors.accent, fontWeight: '600' },
    teacherRow: {
      flexDirection: 'row',
      alignItems: 'center',
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
      gap: 10,
    },
    teacherMain: { flex: 1, gap: 3 },
    teacherNameRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    teacherName: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    teacherPhone: { fontSize: 11, color: tokens.colors.fg3 },
    emptyMember: { padding: 16 },
    settings: { gap: 10 },
    mask: { flex: 1, backgroundColor: tokens.colors.scrim, alignItems: 'center', justifyContent: 'center', padding: 24 },
    dialog: { width: '100%', backgroundColor: tokens.colors.surface, borderRadius: tokens.radius.dialog, padding: 18, gap: 12 },
    dialogTitle: { fontSize: 15, fontWeight: '700', color: tokens.colors.fg },
    dialogActions: { flexDirection: 'row', gap: 10 },
    dialogButton: { flex: 1 },
    memberActions: { gap: 12, paddingBottom: 8 },
  });
}
