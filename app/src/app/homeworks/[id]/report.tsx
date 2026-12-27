/**
 * 分数报告页：作业录音从服务器取回报告，跟读练习从本机内存取聚合报告。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { assignmentsApi } from '../../../api/assignments';
import { errorMessage } from '../../../api/client';
import type { AssignmentRecording, SpeechReport } from '../../../api/types';
import {
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
} from '../../../components/base';
import { ReportView } from '../../../components/homework/ReportView';
import { getPracticeReport } from '../../../media/speech/practiceReports';
import { useTheme } from '../../../ui/theme';

export default function AssignmentReportScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{
    id: string;
    sectionId: string;
    recordingId?: string;
    mode?: string;
    practice?: string;
  }>();
  const assignmentId = typeof params.id === 'string' ? params.id : '';
  const sectionId = typeof params.sectionId === 'string' ? params.sectionId : '';
  const recordingId = typeof params.recordingId === 'string' ? params.recordingId : '';
  const practice = params.practice === '1';
  // 同一板块可同时开启读与背：必须按录音所属模式查询，否则会取不到背诵录音。
  const recordingMode: 1 | 2 | undefined =
    params.mode === 'recite' ? 2 : params.mode === 'read' ? 1 : undefined;
  const [recording, setRecording] = useState<AssignmentRecording | null>(null);
  const [practiceReport, setPracticeReportState] = useState<SpeechReport | null>(null);
  const [loading, setLoading] = useState(!practice);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    if (practice) {
      const report = getPracticeReport(assignmentId, sectionId);
      setPracticeReportState(report);
      setError(report ? '' : '报告已失效，请重新练习');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const result = await assignmentsApi.sectionRecordings(assignmentId, sectionId, recordingMode);
      const found = recordingId
        ? result.recordings.find((item) => item.id === recordingId)
        : result.recordings[0];
      setRecording(found ?? null);
      if (!found) {
        setError('没有找到这份报告');
      }
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [assignmentId, practice, recordingId, recordingMode, sectionId]);

  useEffect(() => {
    void load();
  }, [load]);

  if (loading) {
    return <LoadingScreen text="正在加载报告…" />;
  }

  const modeLabel = practice
    ? '跟读练习'
    : recording?.mode === 2
      ? '背诵报告'
      : '朗读报告';

  return (
    <Page
      header={<NavBar title="分数报告" subtitle={modeLabel} onBack={() => router.back()} />}
      footer={
        <View style={styles.footer}>
          <PrimaryButton title="返回课本" onPress={() => router.back()} block />
        </View>
      }
    >
      {error && !practiceReport && !recording ? (
        <ErrorState message={error} onRetry={() => void load()} />
      ) : (
        <ReportView
          report={practice ? practiceReport : recording?.report ?? null}
          modeLabel={modeLabel}
          systemScore={practice ? null : recording?.systemScore ?? null}
          teacherScore={practice ? null : recording?.teacherScore ?? null}
        />
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    footer: { paddingTop: 8 },
  });
}
