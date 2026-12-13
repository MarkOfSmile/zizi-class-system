/**
 * 教师查看单个学生的读/背报告、改总分与其它作业批改。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, Image, Pressable, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../../../../../api/client';
import { resolveStorageUrl } from '../../../../../../../api/storage';
import { teacherApi } from '../../../../../../../api/teacher';
import type {
  AssignmentRecording,
  TeacherAssignmentSection,
  TeacherAssignmentStudent,
} from '../../../../../../../api/types';
import {
  BottomSheet,
  Card,
  Chip,
  ErrorState,
  NavBar,
  Page,
  PrimaryButton,
  SectionHeader,
  StatusTag,
  TextField,
  type StatusTone,
} from '../../../../../../../components/base';
import { ReportView } from '../../../../../../../components/homework/ReportView';
import { useToast } from '../../../../../../../ui/feedback';
import { useTheme } from '../../../../../../../ui/theme';
import { formatDateTime } from '../../../../../../../utils/format';

function otherLabel(status: number): { label: string; tone: StatusTone } {
  if (status === 2) {
    return { label: '已通过', tone: 'success' };
  }
  if (status === 3) {
    return { label: '未通过', tone: 'danger' };
  }
  if (status === 1) {
    return { label: '待批改', tone: 'pending' };
  }
  return { label: '未提交', tone: 'neutral' };
}

export default function TeacherAssignmentStudentScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string; assignmentId: string; userId: string }>();
  const classId = typeof params.id === 'string' ? params.id : '';
  const assignmentId = typeof params.assignmentId === 'string' ? params.assignmentId : '';
  const userId = typeof params.userId === 'string' ? params.userId : '';
  const [data, setData] = useState<TeacherAssignmentStudent | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [scoreInputs, setScoreInputs] = useState<Record<string, string>>({});
  const [savingScore, setSavingScore] = useState<string | null>(null);
  const [reportRecording, setReportRecording] = useState<AssignmentRecording | null>(null);
  const [passed, setPassed] = useState<boolean | null>(null);
  const [otherScore, setOtherScore] = useState('');
  const [savingGrade, setSavingGrade] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await teacherApi.assignments.studentDetail(classId, assignmentId, userId);
      setData(result);
      const inputs: Record<string, string> = {};
      result.sections.forEach((section) => {
        section.recordings.forEach((recording) => {
          inputs[recording.id] = String(recording.teacherScore ?? recording.systemScore);
        });
      });
      setScoreInputs(inputs);
      setPassed(result.other.status === 2 ? true : result.other.status === 3 ? false : null);
      setOtherScore(result.other.manualScore != null ? String(result.other.manualScore) : '');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [assignmentId, classId, userId]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  const saveScore = async (recording: AssignmentRecording) => {
    const value = Number(scoreInputs[recording.id]);
    if (!Number.isFinite(value) || value < 0 || value > 100) {
      toast('总分必须在 0~100 之间');
      return;
    }
    setSavingScore(recording.id);
    try {
      await teacherApi.assignments.updateScore(classId, assignmentId, recording.id, Math.round(value));
      await load();
      toast('总分已保存');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSavingScore(null);
    }
  };

  const saveGrade = async () => {
    if (passed == null) {
      toast('请选择通过或不通过');
      return;
    }
    const score = Number(otherScore);
    if (!Number.isFinite(score) || score < 0 || score > 100) {
      toast('人工分必须在 0~100 之间');
      return;
    }
    setSavingGrade(true);
    try {
      await teacherApi.assignments.gradeOther(classId, assignmentId, userId, passed, Math.round(score));
      await load();
      toast('批改已保存');
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSavingGrade(false);
    }
  };

  if (loading && !data) {
    return (
      <Page header={<NavBar title="学生作业" onBack={() => router.back()} />}>
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      </Page>
    );
  }
  if (error || !data) {
    return (
      <Page header={<NavBar title="学生作业" onBack={() => router.back()} />}>
        <ErrorState message={error || '学生作业加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  const other = otherLabel(data.other.status);

  return (
    <Page
      header={
        <NavBar
          title={data.displayName}
          subtitle={`${data.className} · ${data.title}`}
          onBack={() => router.back()}
          rightText="刷新"
          onRight={() => void load()}
        />
      }
    >
      {data.sections.length === 0 ? (
        <Text style={styles.hint}>这次作业还没有选中的板块。</Text>
      ) : (
        data.sections.map((section) => (
          <SectionCard
            key={section.id}
            section={section}
            scoreInputs={scoreInputs}
            savingScore={savingScore}
            onChangeScore={(recordingId, value) => setScoreInputs((current) => ({ ...current, [recordingId]: value }))}
            onSaveScore={(recording) => void saveScore(recording)}
            onViewReport={setReportRecording}
            styles={styles}
          />
        ))
      )}

      <SectionHeader title="其它作业" />
      <Card padding={14} style={styles.otherCard}>
        <View style={styles.rowBetween}>
          <Text style={styles.otherTitle}>学生提交</Text>
          <StatusTag tone={other.tone}>{other.label}</StatusTag>
        </View>
        <Text style={styles.note}>{data.other.note?.trim() || '学生没有填写说明'}</Text>
        {data.other.files.length > 0 ? (
          <View style={styles.grid}>
            {data.other.files.map((file) => (
              <View key={file.id} style={styles.thumbWrap}>
                {file.url ? (
                  <Image source={{ uri: resolveStorageUrl(file.url) }} style={styles.thumb} resizeMode="cover" />
                ) : (
                  <View style={[styles.thumb, styles.thumbEmpty]}>
                    <Text style={styles.hint}>图片</Text>
                  </View>
                )}
              </View>
            ))}
          </View>
        ) : (
          <Text style={styles.hint}>0 附件</Text>
        )}
        {data.other.submittedAt ? (
          <Text style={styles.hint}>提交 {formatDateTime(data.other.submittedAt)}</Text>
        ) : null}
        {data.other.status !== 0 ? (
          <>
            <View style={styles.chipWrap}>
              <Chip label="通过" active={passed === true} onPress={() => setPassed(true)} />
              <Chip label="不通过" active={passed === false} onPress={() => setPassed(false)} />
            </View>
            <TextField
              label="人工分"
              value={otherScore}
              onChangeText={setOtherScore}
              keyboardType="number-pad"
              placeholder="0~100"
            />
            <PrimaryButton title="保存批改" onPress={() => void saveGrade()} loading={savingGrade} block />
          </>
        ) : (
          <Text style={styles.hint}>学生提交后才能批改。</Text>
        )}
      </Card>

      <BottomSheet
        visible={reportRecording != null}
        title={reportRecording ? (reportRecording.mode === 2 ? '背诵报告' : '朗读报告') : '分数报告'}
        onClose={() => setReportRecording(null)}
        maxHeightRatio={0.9}
      >
        <ReportView
          report={reportRecording?.report ?? null}
          modeLabel={reportRecording?.mode === 2 ? '背诵' : '朗读'}
          systemScore={reportRecording?.systemScore ?? null}
          teacherScore={reportRecording?.teacherScore ?? null}
        />
      </BottomSheet>
    </Page>
  );
}

function SectionCard({
  section,
  scoreInputs,
  savingScore,
  onChangeScore,
  onSaveScore,
  onViewReport,
  styles,
}: {
  section: TeacherAssignmentSection;
  scoreInputs: Record<string, string>;
  savingScore: string | null;
  onChangeScore: (recordingId: string, value: string) => void;
  onSaveScore: (recording: AssignmentRecording) => void;
  onViewReport: (recording: AssignmentRecording) => void;
  styles: ReturnType<typeof createStyles>;
}) {
  return (
    <Card padding={14} style={styles.sectionCard}>
      <View style={styles.rowBetween}>
        <View style={styles.sectionTitleRow}>
          <Text style={styles.sectionTitle}>第 {section.pageNo} 页 {section.sectionCode} 块</Text>
          {section.readEnabled ? <StatusTag tone="pending">读</StatusTag> : null}
          {section.reciteEnabled ? <StatusTag tone="accent">背</StatusTag> : null}
        </View>
        <Text style={styles.hint}>
          {section.readEnabled ? `有效 ${section.readValidCount}/${section.readRequiredCount}` : ''}
          {section.readEnabled && section.reciteEnabled ? ' · ' : ''}
          {section.reciteEnabled ? (section.recitePassed ? '已达标' : '未达标') : ''}
        </Text>
      </View>
      {section.recordings.length === 0 ? (
        <Text style={styles.hint}>还没有录音。</Text>
      ) : (
        section.recordings.map((recording) => (
          <View key={recording.id} style={styles.recording}>
            <View style={styles.rowBetween}>
              <Text style={styles.recordingTime}>{formatDateTime(recording.submittedAt)}</Text>
              <StatusTag tone={recording.passed ? 'success' : 'danger'}>
                {recording.mode === 2 ? (recording.passed ? '已达标' : '未达标') : (recording.passed ? '计有效' : '未达线')}
              </StatusTag>
            </View>
            <View style={styles.recordingRow}>
              <Text style={styles.recordingScore}>{recording.currentScore}</Text>
              <Text style={styles.hint}>系统 {recording.systemScore}{recording.teacherScore != null ? ` · 老师 ${recording.teacherScore}` : ''}</Text>
              <Pressable onPress={() => onViewReport(recording)} hitSlop={8}>
                <Text style={styles.link}>看报告</Text>
              </Pressable>
            </View>
            <View style={styles.scoreRow}>
              <TextField
                value={scoreInputs[recording.id] ?? ''}
                onChangeText={(value) => onChangeScore(recording.id, value)}
                keyboardType="number-pad"
                style={styles.scoreInput}
                placeholder="老师分"
              />
              <PrimaryButton
                title="保存"
                compact
                onPress={() => onSaveScore(recording)}
                loading={savingScore === recording.id}
                style={styles.scoreButton}
              />
            </View>
          </View>
        ))
      )}
    </Card>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', minHeight: 160 },
    hint: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    sectionCard: { gap: 10, marginBottom: 10 },
    rowBetween: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
    sectionTitleRow: { flexDirection: 'row', alignItems: 'center', gap: 6 },
    sectionTitle: { fontSize: 14, fontWeight: '700', color: tokens.colors.fg },
    recording: {
      gap: 8,
      padding: 10,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    recordingTime: { fontSize: 11, color: tokens.colors.fg3 },
    recordingRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    recordingScore: { fontSize: 24, fontWeight: '700', color: tokens.colors.accent },
    link: { fontSize: 12, fontWeight: '600', color: tokens.colors.accent },
    scoreRow: { flexDirection: 'row', alignItems: 'flex-end', gap: 8 },
    scoreInput: { flex: 1 },
    scoreButton: { marginBottom: 1 },
    otherCard: { gap: 10 },
    otherTitle: { fontSize: 14, fontWeight: '700', color: tokens.colors.fg },
    note: { fontSize: 12.5, lineHeight: 19, color: tokens.colors.fg2 },
    grid: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    thumbWrap: { width: '31%', aspectRatio: 1 },
    thumb: { width: '100%', height: '100%', borderRadius: tokens.radius.thumb, backgroundColor: tokens.colors.surface2 },
    thumbEmpty: { alignItems: 'center', justifyContent: 'center' },
    chipWrap: { flexDirection: 'row', gap: 8 },
  });
}
