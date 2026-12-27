/**
 * 发布/修改作业：按班级已导入课本 → 单元 → 页面选读背板块，设置指标、其它说明/标签、班级与截止时间。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, Switch, Text, View } from 'react-native';
import { errorMessage } from '../../../api/client';
import { teacherApi } from '../../../api/teacher';
import type {
  AssignmentPage,
  AssignmentSection,
  AssignmentLessonSummary,
  ClassSummary,
} from '../../../api/types';
import {
  BottomSheet,
  Card,
  Chip,
  ErrorState,
  NavBar,
  Page,
  PrimaryButton,
  SectionHeader,
  TextField,
} from '../../../components/base';
import { PageViewer } from '../../../components/textbook/PageViewer';
import { useToast } from '../../../ui/feedback';
import { useTheme } from '../../../ui/theme';
import {
  groupLessonsByTextbook,
  lessonsInUnit,
  mergeMissingLessonSummaries,
  textbookKeyOf,
} from '../../../utils/assignmentLessons';

interface SelectedSection {
  key: string;
  lessonId: string;
  pageId: string;
  sectionId: string;
  pageNo: number;
  code: string;
  title: string;
  read: boolean;
  recite: boolean;
}

const MAX_TAGS = 5;
const MAX_TAG_LENGTH = 10;
const MAX_DESCRIPTION = 500;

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

function selectionKey(section: AssignmentSection | { sourceSectionId: string }): string {
  return String(section.sourceSectionId);
}

export default function AssignmentEditScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ classId?: string; homeworkId?: string }>();
  const classId = typeof params.classId === 'string' ? params.classId : '';
  const homeworkId = typeof params.homeworkId === 'string' ? params.homeworkId : '';
  const editing = Boolean(homeworkId);

  const [classes, setClasses] = useState<ClassSummary[]>([]);
  const [lessons, setLessons] = useState<AssignmentLessonSummary[]>([]);
  const [selectedClassIds, setSelectedClassIds] = useState<string[]>(classId ? [classId] : []);
  const [textbookKey, setTextbookKey] = useState('');
  const [unitName, setUnitName] = useState('');
  const [pages, setPages] = useState<AssignmentPage[]>([]);
  const [selected, setSelected] = useState<Record<string, SelectedSection>>({});
  const [currentPageNo, setCurrentPageNo] = useState(0);
  const [activeKey, setActiveKey] = useState<string | null>(null);
  const [sheetVisible, setSheetVisible] = useState(false);
  const [readLine, setReadLine] = useState('80');
  const [validCount, setValidCount] = useState('2');
  const [reciteLine, setReciteLine] = useState('80');
  const [description, setDescription] = useState('');
  const [tags, setTags] = useState<string[]>([]);
  const [tagInput, setTagInput] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [dueTime, setDueTime] = useState('18:00');
  const [loading, setLoading] = useState(true);
  const [loadingContent, setLoadingContent] = useState(false);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const unitLoadSeqRef = useRef(0);

  const selectedList = useMemo(
    () => Object.values(selected).filter((item) => item.read || item.recite),
    [selected],
  );
  const active = activeKey ? selected[activeKey] : null;
  const textbookGroups = useMemo(() => groupLessonsByTextbook(lessons), [lessons]);
  const currentTextbook = textbookGroups.find((item) => item.key === textbookKey) ?? null;
  const activeSection = useMemo(
    () => pages
      .flatMap((page) => page.sections)
      .find((section) => selectionKey(section) === activeKey) ?? null,
    [activeKey, pages],
  );

  const loadUnitPages = useCallback(async (
    sourceLessons: AssignmentLessonSummary[],
    targetTextbookKey: string,
    targetUnitName: string,
    targetPageNo?: number,
  ) => {
    const seq = unitLoadSeqRef.current + 1;
    unitLoadSeqRef.current = seq;
    const unitLessons = lessonsInUnit(sourceLessons, targetTextbookKey, targetUnitName);
    if (unitLessons.length === 0) {
      setPages([]);
      setCurrentPageNo(0);
      setLoadingContent(false);
      return;
    }
    setLoadingContent(true);
    try {
      const contents = await Promise.all(
        unitLessons.map((lesson) => teacherApi.assignments.lessonContent(lesson.lessonId)),
      );
      if (seq !== unitLoadSeqRef.current) {
        return;
      }
      const mergedPages = contents
        .flatMap((content) => content.pages)
        .sort((left, right) => left.pageNo - right.pageNo);
      setPages(mergedPages);
      const nextPageNo = targetPageNo != null && mergedPages.some((page) => page.pageNo === targetPageNo)
        ? targetPageNo
        : (mergedPages[0]?.pageNo ?? 0);
      setCurrentPageNo(nextPageNo);
    } catch (err) {
      if (seq === unitLoadSeqRef.current) {
        toast(errorMessage(err));
        setPages([]);
      }
    } finally {
      if (seq === unitLoadSeqRef.current) {
        setLoadingContent(false);
      }
    }
  }, [toast]);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const classList = await teacherApi.classes.list();
      const owned = classList.filter((item) => item.owner === true);
      setClasses(owned);
      if (!editing && owned.length === 0) {
        toast('请先创建班级');
        router.replace('/teacher/classes/new');
        return;
      }
      if (editing) {
        const detail = await teacherApi.assignments.editDetail(homeworkId);
        setSelectedClassIds(detail.classIds);
        setReadLine(String(detail.readScoreLine));
        setValidCount(String(detail.readValidCount));
        setReciteLine(String(detail.reciteScoreLine));
        setDescription(detail.otherDescription ?? '');
        setTags(detail.otherTags ?? []);
        const due = new Date(detail.dueAt);
        if (!Number.isNaN(due.getTime())) {
          setDueDate(dateText(due));
          setDueTime(timeText(due));
        }
        const preselected: Record<string, SelectedSection> = {};
        detail.sections.forEach((section) => {
          preselected[String(section.sourceSectionId)] = {
            key: String(section.sourceSectionId),
            lessonId: String(section.sourceLessonId),
            pageId: String(section.sourcePageId),
            sectionId: String(section.sourceSectionId),
            pageNo: section.pageNo,
            code: section.sectionCode,
            title: section.sectionTitle,
            read: section.readEnabled,
            recite: section.reciteEnabled,
          };
        });
        setSelected(preselected);
        const rawLessons = await teacherApi.assignments.lessons(detail.classIds);
        const merged = mergeMissingLessonSummaries(rawLessons, detail.sections);
        setLessons(merged);
        const firstSection = detail.sections[0];
        const firstMeta = firstSection
          ? merged.find((lesson) => String(lesson.lessonId) === String(firstSection.sourceLessonId))
          : null;
        const initialTextbookKey = firstMeta
          ? textbookKeyOf(firstMeta)
          : firstSection ? `name:${firstSection.textbookName}` : '';
        const initialUnit = firstMeta?.unitName ?? firstSection?.unitName ?? '';
        if (initialTextbookKey && initialUnit) {
          setTextbookKey(initialTextbookKey);
          setUnitName(initialUnit);
          await loadUnitPages(merged, initialTextbookKey, initialUnit, firstSection?.pageNo);
        } else {
          const groups = groupLessonsByTextbook(merged);
          const firstTextbook = groups[0];
          const firstUnit = firstTextbook?.units[0];
          if (firstTextbook && firstUnit) {
            setTextbookKey(firstTextbook.key);
            setUnitName(firstUnit.name);
            await loadUnitPages(merged, firstTextbook.key, firstUnit.name);
          }
        }
      } else {
        const defaultDate = new Date(Date.now() + 5 * 24 * 60 * 60 * 1000);
        setDueDate(dateText(defaultDate));
        setDueTime('18:00');
        const initialClassIds = classId ? [classId] : [];
        const rawLessons = initialClassIds.length > 0
          ? await teacherApi.assignments.lessons(initialClassIds)
          : [];
        setLessons(rawLessons);
        const groups = groupLessonsByTextbook(rawLessons);
        const firstTextbook = groups[0];
        const firstUnit = firstTextbook?.units[0];
        if (firstTextbook && firstUnit) {
          setTextbookKey(firstTextbook.key);
          setUnitName(firstUnit.name);
          await loadUnitPages(rawLessons, firstTextbook.key, firstUnit.name);
        }
      }
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [classId, editing, homeworkId, loadUnitPages, router, toast]);

  useEffect(() => {
    void load();
  }, [load]);

  const selectTextbook = (nextKey: string) => {
    if (nextKey === textbookKey) {
      return;
    }
    const textbook = textbookGroups.find((item) => item.key === nextKey);
    setTextbookKey(nextKey);
    const firstUnit = textbook?.units[0];
    if (!firstUnit) {
      setUnitName('');
      setPages([]);
      setCurrentPageNo(0);
      return;
    }
    setUnitName(firstUnit.name);
    void loadUnitPages(lessons, nextKey, firstUnit.name);
  };

  const selectUnit = (nextUnitName: string) => {
    if (!textbookKey || nextUnitName === unitName) {
      return;
    }
    setUnitName(nextUnitName);
    void loadUnitPages(lessons, textbookKey, nextUnitName);
  };

  const toggleClass = async (targetClassId: string) => {
    if (editing) {
      return;
    }
    const nextClassIds = selectedClassIds.includes(targetClassId)
      ? selectedClassIds.filter((item) => item !== targetClassId)
      : [...selectedClassIds, targetClassId];
    setSelectedClassIds(nextClassIds);
    const seq = unitLoadSeqRef.current + 1;
    unitLoadSeqRef.current = seq;
    if (nextClassIds.length === 0) {
      setLessons([]);
      setTextbookKey('');
      setUnitName('');
      setPages([]);
      setCurrentPageNo(0);
      setLoadingContent(false);
      return;
    }
    setLoadingContent(true);
    try {
      const rawLessons = await teacherApi.assignments.lessons(nextClassIds);
      if (seq !== unitLoadSeqRef.current) {
        return;
      }
      setLessons(rawLessons);
      const groups = groupLessonsByTextbook(rawLessons);
      const currentTextbookGroup = groups.find((item) => item.key === textbookKey);
      const currentUnit = currentTextbookGroup?.units.find((item) => item.name === unitName);
      if (currentTextbookGroup && currentUnit) {
        await loadUnitPages(rawLessons, currentTextbookGroup.key, currentUnit.name);
        return;
      }
      const firstTextbook = groups[0];
      const firstUnit = firstTextbook?.units[0];
      if (firstTextbook && firstUnit) {
        setTextbookKey(firstTextbook.key);
        setUnitName(firstUnit.name);
        await loadUnitPages(rawLessons, firstTextbook.key, firstUnit.name);
      } else {
        setTextbookKey('');
        setUnitName('');
        setPages([]);
        setCurrentPageNo(0);
        setLoadingContent(false);
      }
    } catch (err) {
      if (seq === unitLoadSeqRef.current) {
        toast(errorMessage(err));
        setLoadingContent(false);
      }
    }
  };

  const openSection = (section: AssignmentSection) => {
    const key = selectionKey(section);
    setSelected((current) => {
      if (current[key]) {
        return current;
      }
      return {
        ...current,
        [key]: {
          key,
          lessonId: String(section.sourceLessonId),
          pageId: String(section.sourcePageId),
          sectionId: String(section.sourceSectionId),
          pageNo: section.pageNo,
          code: section.sectionCode,
          title: section.sectionTitle,
          read: false,
          recite: false,
        },
      };
    });
    setActiveKey(key);
    setSheetVisible(true);
  };

  const focusSelected = (item: SelectedSection) => {
    setActiveKey(item.key);
    setSheetVisible(true);
    const meta = lessons.find((lesson) => String(lesson.lessonId) === String(item.lessonId));
    if (!meta) {
      setCurrentPageNo(item.pageNo);
      return;
    }
    const targetTextbookKey = textbookKeyOf(meta);
    if (targetTextbookKey !== textbookKey || meta.unitName !== unitName) {
      setTextbookKey(targetTextbookKey);
      setUnitName(meta.unitName);
      void loadUnitPages(lessons, targetTextbookKey, meta.unitName, item.pageNo);
      return;
    }
    setCurrentPageNo(item.pageNo);
  };

  const toggleSelection = (field: 'read' | 'recite', value: boolean) => {
    if (!activeKey) {
      return;
    }
    setSelected((current) => {
      const item = current[activeKey];
      if (!item) {
        return current;
      }
      return { ...current, [activeKey]: { ...item, [field]: value } };
    });
  };

  const removeSelection = () => {
    if (!activeKey) {
      return;
    }
    setSelected((current) => {
      const next = { ...current };
      delete next[activeKey];
      return next;
    });
    setSheetVisible(false);
  };

  const addTag = () => {
    const value = tagInput.trim();
    if (!value) {
      return;
    }
    if (value.length > MAX_TAG_LENGTH) {
      toast(`标签最多 ${MAX_TAG_LENGTH} 个字`);
      return;
    }
    if (tags.includes(value)) {
      setTagInput('');
      return;
    }
    if (tags.length >= MAX_TAGS) {
      toast(`最多 ${MAX_TAGS} 个标签`);
      return;
    }
    setTags((current) => [...current, value]);
    setTagInput('');
  };

  const submit = async () => {
    const selections = selectedList;
    if (selections.length === 0) {
      toast('请至少选一段读或背');
      return;
    }
    if (!editing && selectedClassIds.length === 0) {
      toast('请选择目标班级');
      return;
    }
    const dueAt = toIso(dueDate, dueTime);
    if (!dueAt) {
      toast('截止时间格式不正确，请按 YYYY-MM-DD HH:mm 填写');
      return;
    }
    const readScoreLine = Number(readLine);
    const readValidCount = Number(validCount);
    const reciteScoreLine = Number(reciteLine);
    if (![readScoreLine, readValidCount, reciteScoreLine].every((value) => Number.isFinite(value))) {
      toast('读背指标必须是数字');
      return;
    }
    if (readScoreLine < 0 || readScoreLine > 100 || reciteScoreLine < 0 || reciteScoreLine > 100) {
      toast('分数线必须在 0~100 之间');
      return;
    }
    if (readValidCount < 1 || readValidCount > 10) {
      toast('读有效次数必须在 1~10 之间');
      return;
    }
    const sections = selections.map((item) => ({
      lessonId: item.lessonId,
      pageId: item.pageId,
      sectionId: item.sectionId,
      read: item.read,
      recite: item.recite,
    }));
    setSaving(true);
    try {
      const body = {
        sections,
        readScoreLine,
        readValidCount,
        reciteScoreLine,
        otherDescription: description.trim(),
        otherTags: tags,
        dueAt,
      };
      const result = editing
        ? await teacherApi.assignments.update(homeworkId, body)
        : await teacherApi.assignments.publish({ ...body, classIds: selectedClassIds });
      toast(editing ? '已保存' : '已发布');
      router.replace(`/teacher/classes/${result.classIds[0] ?? selectedClassIds[0]}`);
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <Page header={<NavBar title={editing ? '修改作业' : '发布作业'} onBack={() => router.back()} />}>
        <View style={styles.center}>
          <ActivityIndicator color={tokens.colors.accent} />
        </View>
      </Page>
    );
  }
  if (error) {
    return (
      <Page header={<NavBar title={editing ? '修改作业' : '发布作业'} onBack={() => router.back()} />}>
        <ErrorState message={error} onRetry={() => void load()} />
      </Page>
    );
  }

  const units = currentTextbook?.units ?? [];
  const subtitle = currentTextbook
    ? `${currentTextbook.name}${unitName ? ` · ${unitName}` : ''}`
    : '选择课本与页面';

  return (
    <Page
      header={
        <NavBar
          title={editing ? '修改作业' : '发布作业'}
          subtitle={subtitle}
          onBack={() => router.back()}
          rightText={saving ? '保存中' : editing ? '保存' : '发布'}
          onRight={saving ? undefined : () => void submit()}
        />
      }
    >
      {textbookGroups.length > 0 ? (
        <>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.lessonRow}>
            {textbookGroups.map((textbook) => (
              <Chip
                key={textbook.key}
                label={textbook.name}
                active={textbook.key === textbookKey}
                onPress={() => selectTextbook(textbook.key)}
              />
            ))}
          </ScrollView>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.lessonRow}>
            {units.map((unit) => (
              <Chip
                key={unit.name}
                label={unit.name}
                active={unit.name === unitName}
                onPress={() => selectUnit(unit.name)}
              />
            ))}
          </ScrollView>
        </>
      ) : null}

      <View style={styles.viewerWrap}>
        {loadingContent ? (
          <View style={styles.center}>
            <ActivityIndicator color={tokens.colors.accent} />
          </View>
        ) : textbookGroups.length === 0 ? (
          <View style={styles.center}>
            <Text style={styles.emptyHint}>
              所选班级还没有导入课本，请联系管理员在班级详情导入课本后再发布作业。
            </Text>
          </View>
        ) : pages.length === 0 ? (
          <View style={styles.center}>
            <Text style={styles.emptyHint}>该单元暂无可用页面。</Text>
          </View>
        ) : (
          <PageViewer
            pages={pages}
            currentPageNo={currentPageNo}
            onPageChange={setCurrentPageNo}
            selectedSectionId={activeKey}
            onSelectSection={openSection}
            mode="read"
            showMarks={false}
          />
        )}
      </View>

      <Card padding={14} style={styles.card}>
        <View style={styles.rowBetween}>
          <Text style={styles.cardTitle}>已选 {selectedList.length} 块</Text>
          <Text style={styles.hint}>读 {selectedList.filter((item) => item.read).length} · 背 {selectedList.filter((item) => item.recite).length}</Text>
        </View>
        {selectedList.length === 0 ? (
          <Text style={styles.hint}>点页面上的 A/B/C/D 块，选择读或背；左右翻页可跨页选择。</Text>
        ) : (
          <View style={styles.chipWrap}>
            {selectedList.map((item) => (
              <Chip
                key={item.key}
                label={`第${item.pageNo}页 ${item.code}块 · ${item.read && item.recite ? '读+背' : item.read ? '读' : '背'}`}
                onPress={() => focusSelected(item)}
              />
            ))}
          </View>
        )}
      </Card>

      <SectionHeader title="读背指标" />
      <Card padding={14} style={styles.metrics}>
        <TextField label="读分数线" value={readLine} onChangeText={setReadLine} keyboardType="number-pad" />
        <TextField label="读有效次数" value={validCount} onChangeText={setValidCount} keyboardType="number-pad" />
        <TextField label="背分数线" value={reciteLine} onChangeText={setReciteLine} keyboardType="number-pad" />
      </Card>

      <SectionHeader title="其它作业" />
      <Card padding={14} style={styles.card}>
        <TextField
          label="作业说明"
          value={description}
          onChangeText={(value) => setDescription(value.slice(0, MAX_DESCRIPTION))}
          placeholder="例如：听写 Unit 1 单词，写完拍照上传"
          multiline
          maxLength={MAX_DESCRIPTION}
          hint={`${description.length}/${MAX_DESCRIPTION}`}
        />
        <View style={styles.tagRow}>
          <TextField
            label="统计标签"
            value={tagInput}
            onChangeText={setTagInput}
            placeholder="输入标签后点添加"
            maxLength={MAX_TAG_LENGTH}
            style={styles.tagInput}
          />
          <PrimaryButton title="添加" onPress={addTag} compact style={styles.tagAdd} />
        </View>
        <View style={styles.chipWrap}>
          {tags.map((tag) => (
            <Chip
              key={tag}
              label={`${tag} ×`}
              active
              onPress={() => setTags((current) => current.filter((item) => item !== tag))}
            />
          ))}
        </View>
        <Text style={styles.hint}>标签只用于其它作业报表，最多 5 个。</Text>
      </Card>

      <SectionHeader title={editing ? '目标班级（不可修改）' : '目标班级'} />
      <Card padding={14} style={styles.card}>
        {editing ? (
          <Text style={styles.hint}>{classes.filter((item) => selectedClassIds.includes(item.id)).map((item) => item.name).join('、') || '—'}</Text>
        ) : (
          <View style={styles.chipWrap}>
            {classes.map((item) => (
              <Chip
                key={item.id}
                label={item.name}
                active={selectedClassIds.includes(item.id)}
                onPress={() => void toggleClass(item.id)}
              />
            ))}
          </View>
        )}
      </Card>

      <SectionHeader title="截止时间" />
      <Card padding={14} style={styles.dueRow}>
        <TextField
          label="日期"
          value={dueDate}
          onChangeText={setDueDate}
          placeholder="YYYY-MM-DD"
          style={styles.dueDate}
        />
        <TextField
          label="时间"
          value={dueTime}
          onChangeText={setDueTime}
          placeholder="HH:mm"
          style={styles.dueTime}
        />
      </Card>

      <View style={styles.footer}>
        <PrimaryButton
          title={saving ? '保存中…' : editing ? '保存作业' : '发布作业'}
          onPress={() => void submit()}
          loading={saving}
          block
        />
      </View>

      <BottomSheet
        visible={sheetVisible && active != null}
        title={active ? `第 ${active.pageNo} 页 ${active.code} 块 · ${active.title}` : '选择读背'}
        onClose={() => setSheetVisible(false)}
      >
        {active ? (
          <View style={styles.sheet}>
            {activeSection && !activeSection.text?.trim() ? (
              <Text style={styles.hint}>无文字，暂不可选。</Text>
            ) : (
              <>
                <View style={styles.switchRow}>
                  <Text style={styles.switchLabel}>读</Text>
                  <Switch
                    value={active.read}
                    onValueChange={(value) => toggleSelection('read', value)}
                    trackColor={{ true: tokens.colors.accent, false: tokens.colors.surface3 }}
                    thumbColor="#FFFFFF"
                  />
                </View>
                <View style={styles.switchRow}>
                  <Text style={styles.switchLabel}>背</Text>
                  <Switch
                    value={active.recite}
                    onValueChange={(value) => toggleSelection('recite', value)}
                    trackColor={{ true: tokens.colors.accent, false: tokens.colors.surface3 }}
                    thumbColor="#FFFFFF"
                  />
                </View>
                <View style={styles.sheetActions}>
                  <PrimaryButton
                    title="完成"
                    onPress={() => setSheetVisible(false)}
                    block
                  />
                  <Pressable onPress={removeSelection} hitSlop={8}>
                    <Text style={styles.remove}>取消选择</Text>
                  </Pressable>
                </View>
              </>
            )}
          </View>
        ) : null}
      </BottomSheet>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    center: { flex: 1, alignItems: 'center', justifyContent: 'center', minHeight: 120, paddingHorizontal: 24 },
    lessonRow: { gap: 8, paddingVertical: 6, paddingRight: tokens.spacing.page },
    viewerWrap: { height: 430, marginHorizontal: -tokens.spacing.page, marginTop: 2 },
    card: { gap: 10 },
    rowBetween: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
    cardTitle: { fontSize: 14, fontWeight: '700', color: tokens.colors.fg },
    hint: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    emptyHint: { fontSize: 13, lineHeight: 20, color: tokens.colors.fg3, textAlign: 'center' },
    chipWrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    metrics: { gap: 10 },
    tagRow: { flexDirection: 'row', alignItems: 'flex-end', gap: 8 },
    tagInput: { flex: 1 },
    tagAdd: { marginBottom: 1 },
    dueRow: { flexDirection: 'row', gap: 10 },
    dueDate: { flex: 1.6 },
    dueTime: { flex: 1 },
    footer: { paddingVertical: 14 },
    sheet: { gap: 14, paddingBottom: 8 },
    switchRow: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      paddingVertical: 8,
      paddingHorizontal: 12,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    switchLabel: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
    sheetActions: { alignItems: 'center', gap: 10 },
    remove: { fontSize: 12, color: tokens.colors.danger },
  });
}
