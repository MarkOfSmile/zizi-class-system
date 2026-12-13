/**
 * 作业 Tab：跨班作业任务列表，可按班级筛选。
 */
import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { RefreshControl, ScrollView, StyleSheet, Text, View } from 'react-native';
import { assignmentsApi } from '../../api/assignments';
import { errorMessage } from '../../api/client';
import type { AssignmentOverview } from '../../api/types';
import {
  AssignmentTaskRow,
  assignmentTaskRoute,
} from '../../components/assignment/AssignmentTaskRow';
import {
  Card,
  Chip,
  EmptyState,
  ErrorState,
  LoadingBlock,
  NavBar,
  Page,
  SectionHeader,
} from '../../components/base';
import { useSession } from '../../session/SessionProvider';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

export default function AssignmentsScreen() {
  const router = useRouter();
  const toast = useToast();
  const { session } = useSession();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ classId?: string }>();
  const paramClassId = typeof params.classId === 'string' ? params.classId : '';
  const [overview, setOverview] = useState<AssignmentOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const loadedRef = useRef(false);
  const selectedClassId = paramClassId;

  const load = useCallback(async (mode: 'initial' | 'refresh') => {
    if (mode === 'refresh') {
      setRefreshing(true);
    }
    if (!loadedRef.current) {
      setLoading(true);
      setError('');
    }
    try {
      const data = await assignmentsApi.overview();
      setOverview(data);
      loadedRef.current = true;
      setError('');
    } catch (err) {
      if (loadedRef.current) {
        toast(errorMessage(err));
      } else {
        setError(errorMessage(err));
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [toast]);

  useFocusEffect(
    useCallback(() => {
      void load('initial');
    }, [load]),
  );

  const classes = overview?.classes ?? [];
  const selectedClass = classes.find((item) => item.id === selectedClassId);
  const items = (overview?.items ?? []).filter(
    (item) => !selectedClassId || item.classId === selectedClassId,
  );
  const rows = items.flatMap((item) =>
    item.tasks.map((task) => ({
      key: `${item.assignmentId}-${item.classId}-${task.type}-${task.sectionId ?? 'other'}`,
      item,
      task,
    })),
  );
  const isTeacher = session?.profile.teacher === true;

  const openClassEntry = () => {
    if (isTeacher) {
      router.push('/teacher/classes');
    } else {
      router.push('/classes/join');
    }
  };

  return (
    <Page
      header={
        <NavBar
          title="作业"
          subtitle={
            selectedClass
              ? selectedClass.name
              : classes.length > 0
                ? `${classes.length} 个班级`
                : '还没有加入班级'
          }
        />
      }
      refreshControl={
        <RefreshControl
          refreshing={refreshing}
          onRefresh={() => void load('refresh')}
          tintColor={tokens.colors.accent}
          colors={[tokens.colors.accent]}
        />
      }
    >
      {loading ? (
        <LoadingBlock text="正在加载作业…" />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void load('initial')} />
      ) : classes.length === 0 ? (
        <View style={styles.empty}>
          <EmptyState
            title="还没有加入班级"
            description={
              isTeacher
                ? '先在班级管理里创建或加入一个班级。'
                : '向老师要邀请码，加入后就能看到班级作业。'
            }
            actionLabel={isTeacher ? '去班级管理' : '加入班级'}
            onAction={openClassEntry}
            icon="users"
          />
        </View>
      ) : (
        <>
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.chips}
          >
            <Chip
              label="全部"
              active={selectedClassId === ''}
              onPress={() => router.setParams({ classId: '' })}
            />
            {classes.map((item) => (
              <Chip
                key={item.id}
                label={item.name}
                active={selectedClassId === item.id}
                onPress={() => router.setParams({ classId: item.id })}
              />
            ))}
          </ScrollView>

          <SectionHeader
            title={selectedClass ? selectedClass.name : '全部作业'}
            rightNode={<Text style={styles.count}>{rows.length} 个</Text>}
          />

          {rows.length === 0 ? (
            <View style={styles.empty}>
              <EmptyState
                title="暂无作业"
                description="老师发布作业后会出现在这里。"
                icon="script"
              />
            </View>
          ) : (
            <Card>
              {rows.map((row, index) => (
                <View key={row.key}>
                  {index > 0 ? <View style={styles.divider} /> : null}
                  <AssignmentTaskRow
                    item={row.item}
                    task={row.task}
                    onPress={() => router.push(assignmentTaskRoute(row.item, row.task))}
                  />
                </View>
              ))}
            </Card>
          )}
        </>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    chips: { gap: 8, paddingVertical: 2 },
    count: { fontSize: 11, color: tokens.colors.fg3 },
    empty: { paddingVertical: 24 },
    divider: {
      height: StyleSheet.hairlineWidth,
      backgroundColor: tokens.colors.line,
      marginLeft: 54,
    },
  });
}
