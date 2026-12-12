/**
 * 发布/修改作业：多班（仅新建）、多课文、书写要求与截止时间。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { teacherApi } from '../../../api/teacher';
import { textbooksApi } from '../../../api/textbooks';
import type { ClassSummary, Textbook } from '../../../api/types';
import { ensureTextCache } from '../../../offline/resourceCache';
import {
  Card,
  Chip,
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
  SectionHeader,
  StatusTag,
  TextField,
} from '../../../components/base';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';

interface LessonCandidate {
  id: string;
  title: string;
  unitName: string;
  textbookName: string;
}

function pad(value: number): string {
  return String(value).padStart(2, '0');
}

function dateText(date: Date): string {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function timeText(date: Date): string {
  return `${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function toIso(dateValue: string, timeValue: string): string | null {
  const match = dateValue.trim().match(/^(\d{4})-(\d{2})-(\d{2})$/);
  const timeMatch = timeValue.trim().match(/^(\d{2}):(\d{2})$/);
  if (!match || !timeMatch) {
    return null;
  }
  const date = new Date(
    Number(match[1]),
    Number(match[2]) - 1,
    Number(match[3]),
    Number(timeMatch[1]),
    Number(timeMatch[2]),
    0,
  );
  if (Number.isNaN(date.getTime())) {
    return null;
  }
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(
    date.getMinutes(),
  )}:00`;
}

export default function HomeworkEditScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ classId?: string; homeworkId?: string }>();
  const classId = typeof params.classId === 'string' ? params.classId : '';
  const homeworkId = typeof params.homeworkId === 'string' ? params.homeworkId : '';
  const editing = Boolean(homeworkId);

  const [classes, setClasses] = useState<ClassSummary[]>([]);
  const [selectedClassIds, setSelectedClassIds] = useState<string[]>(classId ? [classId] : []);
  const [textbooks, setTextbooks] = useState<Textbook[]>([]);
  const [activeTextbookId, setActiveTextbookId] = useState<string>('');
  const [textbookLessons, setTextbookLessons] = useState<LessonCandidate[]>([]);
  const [selectedLessons, setSelectedLessons] = useState<LessonCandidate[]>([]);
  const [fixedClassNames, setFixedClassNames] = useState<string[]>([]);
  const [requirement, setRequirement] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [dueTime, setDueTime] = useState('23:59');
  const [title, setTitle] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const [lessonLoading, setLessonLoading] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const defaultDate = new Date(Date.now() + 5 * 24 * 60 * 60 * 1000);
      setDueDate(dateText(defaultDate));
      setDueTime('23:59');
      if (editing) {
        const detail = await teacherApi.homeworks.detail(homeworkId);
        setTitle(detail.title);
        setRequirement(detail.writingRequirement);
        const due = new Date(detail.dueAt);
        setDueDate(dateText(due));
        setDueTime(timeText(due));
        setSelectedClassIds(detail.classes.map((item) => item.id));
        setFixedClassNames(detail.classes.map((item) => item.name));
        setSelectedLessons(
          detail.lessons
            .filter((lesson) => lesson.lessonId)
            .map((lesson) => ({
              id: lesson.lessonId as string,
              title: lesson.title,
              unitName: lesson.unitName,
              textbookName: lesson.textbookName,
            })),
        );
        setClasses([]);
        const textbookList = await ensureTextCache(
          'textbook-list',
          'all',
          () => textbooksApi.list(),
        );
        setTextbooks(textbookList);
        if (textbookList[0]) {
          setActiveTextbookId(textbookList[0].id);
        }
      } else {
        const [classList, textbookList] = await Promise.all([
          teacherApi.classes.list(),
          ensureTextCache('textbook-list', 'all', () => textbooksApi.list()),
        ]);
        setClasses(classList);
        setTextbooks(textbookList);
        if (textbookList[0]) {
          setActiveTextbookId(textbookList[0].id);
        }
      }
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [editing, homeworkId]);

  useEffect(() => {
    void load();
  }, [load]);

  const loadTextbookLessons = useCallback(async (textbookId: string) => {
    if (!textbookId) {
      setTextbookLessons([]);
      return;
    }
    setLessonLoading(true);
    try {
      const detail = await ensureTextCache(
        'textbook-lessons',
        textbookId,
        () => textbooksApi.lessons(textbookId),
      );
      setTextbookLessons(
        detail.lessons.map((lesson) => ({
          id: lesson.id,
          title: lesson.title,
          unitName: lesson.unitName,
          textbookName: detail.name,
        })),
      );
    } catch (err) {
      toast(errorMessage(err));
      setTextbookLessons([]);
    } finally {
      setLessonLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    if (!editing) {
      void loadTextbookLessons(activeTextbookId);
    }
  }, [activeTextbookId, editing, loadTextbookLessons]);

  const toggleClass = (id: string) => {
    if (editing) {
      return;
    }
    setSelectedClassIds((current) =>
      current.includes(id) ? current.filter((item) => item !== id) : [...current, id],
    );
  };

  const toggleLesson = (lesson: LessonCandidate) => {
    setSelectedLessons((current) => {
      if (current.some((item) => item.id === lesson.id)) {
        return current.filter((item) => item.id !== lesson.id);
      }
      if (current.length >= 20) {
        toast('每次作业最多选择 20 篇课文');
        return current;
      }
      return [...current, lesson];
    });
  };

  const save = async () => {
    if (!requirement.trim()) {
      toast('请填写书写要求（不超过200个字）');
      return;
    }
    if (selectedLessons.length === 0) {
      toast('请至少选择一篇课文');
      return;
    }
    if (!editing && selectedClassIds.length === 0) {
      toast('请至少选择一个班级');
      return;
    }
    const dueAt = toIso(dueDate, dueTime);
    if (!dueAt) {
      toast('截止时间格式不正确');
      return;
    }
    setSaving(true);
    try {
      if (editing) {
        await teacherApi.homeworks.update(homeworkId, {
          lessons: selectedLessons.map((lesson) => ({ lessonId: lesson.id })),
          writingRequirement: requirement.trim(),
          dueAt,
        });
        toast('作业已保存');
        router.back();
      } else {
        await teacherApi.homeworks.publish({
          classIds: selectedClassIds,
          lessons: selectedLessons.map((lesson) => ({ lessonId: lesson.id })),
          writingRequirement: requirement.trim(),
          dueAt,
        });
        toast('作业已发布');
        router.replace(`/teacher/classes/${selectedClassIds[0]}`);
      }
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <LoadingScreen text="正在准备作业…" />;
  }

  if (error) {
    return (
      <Page header={<NavBar title={editing ? '修改作业' : '发布作业'} onBack={() => router.back()} />}>
        <ErrorState message={error} onRetry={() => void load()} />
      </Page>
    );
  }

  return (
    <Page
      header={
        <NavBar
          title={editing ? '修改作业' : '发布作业'}
          subtitle={editing ? title : undefined}
          onBack={() => router.back()}
        />
      }
      footer={
        <View style={styles.footer}>
          <PrimaryButton
            title={editing ? '保存修改' : '发布作业'}
            onPress={() => void save()}
            loading={saving}
            block
          />
        </View>
      }
    >
      <SectionHeader title="目标班级" />
      {editing ? (
        <View style={styles.chips}>
          {fixedClassNames.map((name) => (
            <StatusTag key={name} tone="accent">
              {name}
            </StatusTag>
          ))}
          <Text style={styles.hint}>发布后不能更换目标班级</Text>
        </View>
      ) : (
        <View style={styles.chips}>
          {classes.map((clazz) => (
            <Chip
              key={clazz.id}
              label={clazz.name}
              active={selectedClassIds.includes(clazz.id)}
              onPress={() => toggleClass(clazz.id)}
            />
          ))}
        </View>
      )}

      <SectionHeader title={`课文（已选 ${selectedLessons.length}/20）`} />
      {editing ? (
        <Text style={styles.hint}>修改课文会生成新版本，学生需补全新课文后重新提交。</Text>
      ) : null}
      {selectedLessons.length > 0 ? (
        <View style={styles.chips}>
          {selectedLessons.map((lesson, index) => (
            <Chip
              key={lesson.id}
              label={`${index + 1}. ${lesson.title}`}
              active
              onPress={() => toggleLesson(lesson)}
            />
          ))}
        </View>
      ) : null}
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
        {textbooks.map((textbook) => (
          <Chip
            key={textbook.id}
            label={textbook.name}
            active={textbook.id === activeTextbookId}
            onPress={() => setActiveTextbookId(textbook.id)}
          />
        ))}
      </ScrollView>
      <Card padding={4}>
        {lessonLoading ? (
          <View style={styles.center}>
            <ActivityIndicator color={tokens.colors.accent} />
          </View>
        ) : textbookLessons.length === 0 ? (
          <Text style={styles.empty}>这个课本还没有课文。</Text>
        ) : (
          textbookLessons.map((lesson) => {
            const selected = selectedLessons.some((item) => item.id === lesson.id);
            return (
              <Pressable
                key={lesson.id}
                onPress={() => toggleLesson(lesson)}
                style={({ pressed }) => [styles.lessonRow, selected && styles.lessonSelected, pressed && styles.pressed]}
              >
                <View style={styles.lessonMain}>
                  <Text style={styles.lessonTitle} numberOfLines={1}>
                    {lesson.title}
                  </Text>
                  <Text style={styles.lessonMeta}>{lesson.unitName}</Text>
                </View>
                {selected ? <StatusTag tone="accent">已选</StatusTag> : <StatusTag>选择</StatusTag>}
              </Pressable>
            );
          })
        )}
      </Card>

      <SectionHeader title="书写要求与截止时间" />
      <Card padding={16} style={styles.formCard}>
        <TextField
          label="书写要求"
          required
          value={requirement}
          onChangeText={setRequirement}
          placeholder="例如：用四线三格抄写单词，每词两遍。"
          multiline
          maxLength={200}
          hint={`${requirement.length}/200`}
        />
        <View style={styles.dueRow}>
          <TextField
            label="截止日期"
            required
            value={dueDate}
            onChangeText={setDueDate}
            placeholder="YYYY-MM-DD"
            style={styles.dueDate}
          />
          <TextField
            label="时间"
            required
            value={dueTime}
            onChangeText={setDueTime}
            placeholder="HH:mm"
            style={styles.dueTime}
          />
        </View>
        <Text style={styles.hint}>默认发布后 5 天，截止时间必须晚于当前时间。</Text>
      </Card>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    chips: { flexDirection: 'row', flexWrap: 'wrap', gap: 8, paddingVertical: 2 },
    hint: { fontSize: 11, lineHeight: 18, color: tokens.colors.fg3 },
    center: { alignItems: 'center', paddingVertical: 24 },
    empty: { padding: 16, fontSize: 12, color: tokens.colors.fg3 },
    lessonRow: {
      minHeight: 54,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 12,
      paddingVertical: 9,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    lessonSelected: { backgroundColor: tokens.colors.surface2 },
    pressed: { opacity: 0.85 },
    lessonMain: { flex: 1, gap: 3 },
    lessonTitle: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    lessonMeta: { fontSize: 11, color: tokens.colors.fg3 },
    formCard: { gap: 12 },
    dueRow: { flexDirection: 'row', gap: 10 },
    dueDate: { flex: 1.6 },
    dueTime: { flex: 1 },
    footer: {
      paddingHorizontal: tokens.spacing.page,
      paddingTop: 8,
      paddingBottom: tokens.spacing.gap12,
      backgroundColor: tokens.colors.bg,
    },
  });
}
