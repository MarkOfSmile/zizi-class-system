/**
 * 发布作业页的课本/单元分组：把可选课文按课本、单元组织，供「课本 → 单元 → 页面」选择。
 */
import type { AssignmentLessonSummary } from '../api/types';

export interface AssignmentUnitGroup {
  name: string;
  unitSort: number | null;
  lessons: AssignmentLessonSummary[];
}

export interface AssignmentTextbookGroup {
  key: string;
  name: string;
  grade: number | null;
  semester: number | null;
  units: AssignmentUnitGroup[];
}

/** 课本分组键：优先使用课本 id，夹具/旧数据退回课本名称。 */
export function textbookKeyOf(
  lesson: Pick<AssignmentLessonSummary, 'textbookId' | 'textbookName'>,
): string {
  return lesson.textbookId ? `id:${lesson.textbookId}` : `name:${lesson.textbookName}`;
}

/** 按课本、单元分组并保持后端返回的课本/课文顺序。 */
export function groupLessonsByTextbook(lessons: AssignmentLessonSummary[]): AssignmentTextbookGroup[] {
  const textbookMap = new Map<string, AssignmentTextbookGroup>();
  const unitMaps = new Map<string, Map<string, AssignmentUnitGroup>>();
  lessons.forEach((lesson) => {
    const key = textbookKeyOf(lesson);
    let textbook = textbookMap.get(key);
    if (!textbook) {
      textbook = {
        key,
        name: lesson.textbookName,
        grade: lesson.grade ?? null,
        semester: lesson.semester ?? null,
        units: [],
      };
      textbookMap.set(key, textbook);
      unitMaps.set(key, new Map());
    }
    const unitMap = unitMaps.get(key) as Map<string, AssignmentUnitGroup>;
    let unit = unitMap.get(lesson.unitName);
    if (!unit) {
      unit = {
        name: lesson.unitName,
        unitSort: lesson.unitSort ?? null,
        lessons: [],
      };
      unitMap.set(lesson.unitName, unit);
      textbook.units.push(unit);
    }
    unit.lessons.push(lesson);
  });
  textbookMap.forEach((textbook) => {
    textbook.units.sort((left, right) => {
      if (left.unitSort != null && right.unitSort != null && left.unitSort !== right.unitSort) {
        return left.unitSort - right.unitSort;
      }
      return 0;
    });
  });
  return [...textbookMap.values()];
}

/** 某课本某单元下的课文列表。 */
export function lessonsInUnit(
  lessons: AssignmentLessonSummary[],
  textbookKey: string,
  unitName: string,
): AssignmentLessonSummary[] {
  return lessons.filter(
    (lesson) => textbookKeyOf(lesson) === textbookKey && lesson.unitName === unitName,
  );
}

/** 修改作业时，把已选板块对应但不在当前可选列表中的课文补成摘要，保证仍能定位并加载内容。 */
export function mergeMissingLessonSummaries(
  lessons: AssignmentLessonSummary[],
  sections: {
    sourceLessonId: string;
    sourcePageId: string;
    sourceSectionId: string;
    textbookName: string;
    unitName: string;
    lessonTitle: string;
    pageNo: number;
    sectionCode: string;
    sectionTitle: string;
    readEnabled: boolean;
    reciteEnabled: boolean;
  }[],
): AssignmentLessonSummary[] {
  const result = [...lessons];
  const existing = new Set(result.map((lesson) => lesson.lessonId));
  sections.forEach((section) => {
    const lessonId = String(section.sourceLessonId);
    if (existing.has(lessonId)) {
      return;
    }
    existing.add(lessonId);
    const sameTextbook = result.find((lesson) => lesson.textbookName === section.textbookName) ?? null;
    const sameUnit = result.find(
      (lesson) => lesson.textbookName === section.textbookName && lesson.unitName === section.unitName,
    ) ?? null;
    result.push({
      lessonId,
      textbookId: sameTextbook?.textbookId ?? null,
      textbookName: section.textbookName,
      grade: sameTextbook?.grade ?? null,
      semester: sameTextbook?.semester ?? null,
      unitName: section.unitName,
      unitSort: sameUnit?.unitSort ?? null,
      lessonTitle: section.lessonTitle,
      pageCount: 0,
      sectionCount: 0,
    });
  });
  return result;
}
