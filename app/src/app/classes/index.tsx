/**
 * 学生班级列表：我的班级、待完成数与加入班级入口。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, FlatList, StyleSheet, View } from 'react-native';
import { classesApi } from '../../api/classes';
import { errorMessage } from '../../api/client';
import type { ClassSummary } from '../../api/types';
import { EmptyState, ErrorState, NavBar, Page } from '../../components/base';
import { ClassCard } from '../../components/class/ClassCard';
import { useTheme } from '../../ui/theme';

export default function StudentClassesScreen() {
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
      setClasses(await classesApi.list());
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
          title="我的班级"
          onBack={() => router.back()}
          rightText="加入班级"
          onRight={() => router.push('/classes/join')}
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
            mode="student"
            onPress={() => router.push({ pathname: '/assignments', params: { classId: item.id } })}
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
                title="还没有加入班级"
                description="向老师索取邀请码，或搜索班级申请加入，加入后就能看到班级作业。"
                actionLabel="加入班级"
                onAction={() => router.push('/classes/join')}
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
