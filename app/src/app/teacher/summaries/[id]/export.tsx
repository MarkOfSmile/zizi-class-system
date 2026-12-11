/**
 * 周汇总导出：分享卡预览、保存相册与系统分享。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ScrollView, StyleSheet, View } from 'react-native';
import { errorMessage } from '../../../../api/client';
import { teacherApi } from '../../../../api/teacher';
import type { WeeklySummary } from '../../../../api/types';
import {
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SecondaryButton,
} from '../../../../components/base';
import { SummaryShareCard } from '../../../../components/summary/SummaryShareCard';
import { saveOrShareView, type ViewRef } from '../../../../media';
import { useToast } from '../../../../ui/feedback';
import { useTheme } from '../../../../ui/theme';

export default function SummaryExportScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ id: string }>();
  const summaryId = typeof params.id === 'string' ? params.id : '';
  const [summary, setSummary] = useState<WeeklySummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const cardRef = useRef<ViewRef>(null);

  const load = useCallback(async () => {
    setError('');
    try {
      setSummary(await teacherApi.summaries.detail(summaryId));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [summaryId]);

  useEffect(() => {
    void load();
  }, [load]);

  const exportView = async (action: 'save' | 'share') => {
    if (busy) {
      return;
    }
    setBusy(true);
    try {
      const result = await saveOrShareView(cardRef, action);
      toast(result.message);
    } finally {
      setBusy(false);
    }
  };

  if (loading) {
    return <LoadingScreen text="正在准备导出…" />;
  }

  if (error || !summary) {
    return (
      <Page header={<NavBar title="生成图片" onBack={() => router.back()} />}>
        <ErrorState message={error || '汇总加载失败'} onRetry={() => void load()} />
      </Page>
    );
  }

  return (
    <Page
      header={<NavBar title="生成图片" subtitle={summary.className} onBack={() => router.back()} />}
      footer={
        <View style={styles.footer}>
          <SecondaryButton
            title="保存到相册"
            onPress={() => void exportView('save')}
            disabled={busy}
            style={styles.footerButton}
          />
          <PrimaryButton
            title="系统分享"
            onPress={() => void exportView('share')}
            disabled={busy}
            style={styles.footerButton}
          />
        </View>
      }
    >
      <ScrollView contentContainerStyle={styles.preview}>
        <SummaryShareCard ref={cardRef} summary={summary} />
      </ScrollView>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    preview: { alignItems: 'center', paddingVertical: 8 },
    footer: {
      flexDirection: 'row',
      gap: 10,
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
    footerButton: { flex: 1 },
  });
}
