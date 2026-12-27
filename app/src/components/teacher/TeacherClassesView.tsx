/**
 * 老师班级列表：创建/协作班级卡、空态、新建入口与错误重试；可嵌在首页 Tab 或独立页面。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, FlatList, StyleSheet, View } from 'react-native';
import { errorMessage } from '../../api/client';
import { teacherApi } from '../../api/teacher';
import type { ClassSummary } from '../../api/types';
import { EmptyState, ErrorState, NavBar, Page } from '../base';
import { ClassCard } from '../class/ClassCard';
import { useTheme } from '../../ui/theme';

export interface TeacherClassesViewProps {
  /** 独立页面传入返回回调；首页 Tab 不传则不显示返回按钮。 */
  onBack?: () => void;
}

export function TeacherClassesView({ onBack }: TeacherClassesViewProps) {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [classes, setClasses] = useState<ClassSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async (mode: 'initial' | 'refresh') => {
    if (mode === 'refresh') {
      setRefreshing(true);
    } else {
      setLoading(true);
    }
    setError('');
    try {
      setClasses(await teacherApi.classes.list());
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load('initial');
    }, [load]),
  );

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={
        <NavBar
          title="班级管理"
          onBack={onBack}
          rightText="新建班级"
          onRight={() => router.push('/teacher/classes/new')}
        />
      }
    >
      <FlatList
        data={loading || error ? [] : classes}
        keyExtractor={(item) => item.id}
        contentContainerStyle={styles.list}
        refreshing={refreshing}
        onRefresh={() => void load('refresh')}
        renderItem={({ item }) => (
          <ClassCard
            clazz={item}
            mode="teacher"
            onPress={() => router.push(`/teacher/classes/${item.id}`)}
          />
        )}
        ListEmptyComponent={
          loading ? (
            <View style={styles.center}>
              <ActivityIndicator color={tokens.colors.accent} />
            </View>
          ) : error ? (
            <ErrorState message={error} onRetry={() => void load('initial')} />
          ) : (
            <View style={styles.empty}>
              <EmptyState
                title="还没有班级"
                description="新建班级后，可直接拉学生和教师，也能分享邀请码，然后发布朗读作业。"
                actionLabel="新建班级"
                onAction={() => router.push('/teacher/classes/new')}
                icon="users"
              />
            </View>
          )
        }
      />
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    page: { flex: 1, paddingHorizontal: 0, paddingBottom: 0 },
    list: { flexGrow: 1, paddingHorizontal: tokens.spacing.page, paddingBottom: 24, gap: 10 },
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', paddingVertical: 48 },
    empty: { flex: 1, justifyContent: 'center', paddingVertical: 24 },
  });
}
