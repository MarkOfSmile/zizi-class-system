/**
 * 首页：老师身份直接展示当前管理的班级列表，学生身份展示问候、我的课本预览与跨班作业列表。
 */
import { useFocusEffect, useRouter } from 'expo-router';
import React, { useCallback, useMemo, useRef, useState } from 'react';
import { RefreshControl, StyleSheet, Text, View } from 'react-native';
import { assignmentsApi } from '../../api/assignments';
import { errorMessage } from '../../api/client';
import type { AssignmentOverview } from '../../api/types';
import {
  AssignmentTaskRow,
  assignmentTaskRoute,
} from '../../components/assignment/AssignmentTaskRow';
import {
  Avatar,
  Card,
  EmptyState,
  ErrorState,
  LoadingBlock,
  NavBar,
  Page,
  PrimaryButton,
  SectionHeader,
  Tag,
} from '../../components/base';
import { TeacherClassesView } from '../../components/teacher/TeacherClassesView';
import { useSession } from '../../session/SessionProvider';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

/** 按当前时段生成问候语。 */
function greetingText(): string {
  const hour = new Date().getHours();
  if (hour < 12) {
    return '上午好';
  }
  if (hour < 18) {
    return '下午好';
  }
  return '晚上好';
}

/** 页范围文案：单页显示「4」，多页显示「4~5」。 */
function pageRangeText(pageNos: number[]): string {
  if (pageNos.length === 0) {
    return '';
  }
  const sorted = [...pageNos].sort((left, right) => left - right);
  const first = sorted[0];
  const last = sorted[sorted.length - 1];
  return first === last ? String(first) : `${first}~${last}`;
}

export default function HomeScreen() {
  const { session } = useSession();
  if (session?.profile.teacher === true) {
    return <TeacherClassesView />;
  }
  return <StudentHomeScreen />;
}

function StudentHomeScreen() {
  const router = useRouter();
  const toast = useToast();
  const { session } = useSession();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const profile = session?.profile;
  const [overview, setOverview] = useState<AssignmentOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const loadedRef = useRef(false);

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

  const nickname = profile?.nickname?.trim() || '同学';
  const classes = overview?.classes ?? [];
  const classNames = classes.map((item) => item.name);
  const classLabel = classNames.length > 0 ? classNames.join('、') : '还没有加入班级';
  const textbook = overview?.textbook ?? null;
  const rows = (overview?.items ?? []).flatMap((item) =>
    item.tasks.map((task) => ({
      key: `${item.assignmentId}-${item.classId}-${task.type}-${task.sectionId ?? 'other'}`,
      item,
      task,
    })),
  );
  const readReciteCount = rows.filter((row) => row.task.type !== 'OTHER').length;
  const otherCount = rows.filter((row) => row.task.type === 'OTHER').length;
  const summary =
    rows.length === 0
      ? '今天没有作业。'
      : `今天有 ${readReciteCount} 个读/背任务、${otherCount} 个其它作业。`;

  const openClassEntry = () => {
    if (profile?.teacher === true) {
      router.push('/teacher/classes');
    } else {
      router.push('/classes/join');
    }
  };

  const openTextbook = () => {
    if (!textbook) {
      return;
    }
    const sectionId = textbook.sectionId
      ? `&sectionId=${encodeURIComponent(textbook.sectionId)}`
      : '';
    router.push(`/homeworks/${textbook.assignmentId}?mode=follow${sectionId}`);
  };

  const pageRange = textbook ? pageRangeText(textbook.pageNos) : '';
  const textbookSub = textbook
    ? `第 ${pageRange || '-'} 页 · ${textbook.sectionTitle}`
    : '';

  return (
    <Page
      header={
        <NavBar
          title="首页"
          subtitle={classLabel}
          rightNode={<Avatar name={profile?.nickname} size={32} me />}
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
      ) : (
        <>
          <View style={styles.hero}>
            <Text style={styles.hello}>
              {greetingText()}，{nickname}
            </Text>
            <Text style={styles.helloSub}>{summary}</Text>
          </View>

          {classes.length === 0 ? (
            <View style={styles.empty}>
              <EmptyState
                title="还没有加入班级"
                description={
                  profile?.teacher === true
                    ? '先在班级管理里创建或加入一个班级。'
                    : '向老师要邀请码，或搜索班级申请加入，加入后就能看到班级作业。'
                }
                actionLabel={profile?.teacher === true ? '去班级管理' : '加入班级'}
                onAction={openClassEntry}
                icon="users"
              />
            </View>
          ) : (
            <>
              {textbook ? (
                <>
                  <SectionHeader title="我的课本" />
                  <Card padding={14} style={styles.bookCard}>
                    <View style={styles.previewPages}>
                      {textbook.pageNos.slice(0, 2).map((pageNo) => (
                        <View key={pageNo} style={styles.previewPage}>
                          <Text style={styles.previewPageNo}>{pageNo}</Text>
                        </View>
                      ))}
                    </View>
                    <View style={styles.bookMain}>
                      <Text style={styles.bookKicker} numberOfLines={1}>
                        {textbook.textbookName} · {textbook.unitName} · {textbook.lessonTitle}
                      </Text>
                      <View style={styles.bookTitleRow}>
                        <Text style={styles.bookTitle}>课本预览</Text>
                        <Tag>{textbook.pageCount} 页</Tag>
                      </View>
                      <Text style={styles.bookSub} numberOfLines={2}>
                        {textbookSub}
                      </Text>
                      <PrimaryButton
                        title="进入跟读"
                        compact
                        onPress={openTextbook}
                        style={styles.bookButton}
                      />
                    </View>
                  </Card>
                </>
              ) : null}

              <SectionHeader
                title="作业"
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
        </>
      )}
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    hero: { paddingHorizontal: 2, paddingTop: 2, gap: 4 },
    hello: { fontSize: 24, fontWeight: '700', color: tokens.colors.fg, letterSpacing: 0.2 },
    helloSub: { fontSize: 12, lineHeight: 18, color: tokens.colors.fg3 },
    empty: { paddingVertical: 12 },
    bookCard: { flexDirection: 'row', alignItems: 'center', gap: 12 },
    previewPages: { flexDirection: 'row', gap: 4 },
    previewPage: {
      width: 44,
      height: 60,
      borderRadius: 6,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
      backgroundColor: tokens.colors.surface2,
      alignItems: 'flex-end',
      justifyContent: 'flex-end',
      padding: 4,
    },
    previewPageNo: { fontSize: 10, color: tokens.colors.fg3 },
    bookMain: { flex: 1, minWidth: 0, gap: 3 },
    bookKicker: { fontSize: 10, color: tokens.colors.fg3 },
    bookTitleRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    bookTitle: { fontSize: 16, fontWeight: '600', color: tokens.colors.fg },
    bookSub: { fontSize: 11, lineHeight: 16, color: tokens.colors.fg3 },
    bookButton: { alignSelf: 'flex-start', marginTop: 6 },
    count: { fontSize: 11, color: tokens.colors.fg3 },
    divider: {
      height: StyleSheet.hairlineWidth,
      backgroundColor: tokens.colors.line,
      marginLeft: 54,
    },
  });
}
