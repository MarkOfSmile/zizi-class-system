import {
  groupLessonsByTextbook,
  lessonsInUnit,
  mergeMissingLessonSummaries,
  textbookKeyOf,
} from './assignmentLessons';
import type { AssignmentLessonSummary } from '../api/types';

function lesson(overrides: Partial<AssignmentLessonSummary>): AssignmentLessonSummary {
  return {
    lessonId: '1',
    textbookId: '10',
    textbookName: '四年级上册',
    grade: 4,
    semester: 1,
    unitName: 'Unit 1',
    unitSort: 1,
    lessonTitle: 'Part A',
    pageCount: 1,
    sectionCount: 1,
    ...overrides,
  };
}

describe('assignmentLessons', () => {
  it('groups lessons by textbook and unit in backend order', () => {
    const lessons = [
      lesson({ lessonId: '1', unitName: 'Unit 2', unitSort: 2, lessonTitle: 'Part A' }),
      lesson({ lessonId: '2', unitName: 'Unit 1', unitSort: 1, lessonTitle: 'Ready' }),
      lesson({ lessonId: '3', unitName: 'Unit 1', unitSort: 1, lessonTitle: 'Part A' }),
      lesson({ lessonId: '4', textbookId: '20', textbookName: '四年级下册', semester: 2, unitName: 'Unit 1' }),
    ];
    const groups = groupLessonsByTextbook(lessons);
    expect(groups).toHaveLength(2);
    expect(groups[0].key).toBe('id:10');
    expect(groups[0].name).toBe('四年级上册');
    expect(groups[0].units.map((unit) => unit.name)).toEqual(['Unit 1', 'Unit 2']);
    expect(groups[0].units[0].lessons.map((item) => item.lessonId)).toEqual(['2', '3']);
    expect(groups[1].name).toBe('四年级下册');
    expect(lessonsInUnit(lessons, 'id:10', 'Unit 1').map((item) => item.lessonId)).toEqual(['2', '3']);
  });

  it('falls back to textbook name as group key when textbookId is absent', () => {
    const fixture = lesson({ textbookId: null, textbookName: '三年级上册', grade: null, semester: null, unitSort: null });
    expect(textbookKeyOf(fixture)).toBe('name:三年级上册');
    expect(groupLessonsByTextbook([fixture])[0].key).toBe('name:三年级上册');
  });

  it('adds missing lesson summaries from existing selected sections', () => {
    const merged = mergeMissingLessonSummaries(
      [lesson({ lessonId: '1' })],
      [
        {
          sourceLessonId: '1',
          sourcePageId: '1',
          sourceSectionId: '1',
          textbookName: '四年级上册',
          unitName: 'Unit 1',
          lessonTitle: 'Part A',
          pageNo: 2,
          sectionCode: 'A',
          sectionTitle: 'Part A',
          readEnabled: true,
          reciteEnabled: false,
        },
        {
          sourceLessonId: '9',
          sourcePageId: '9',
          sourceSectionId: '9',
          textbookName: '六年级上册',
          unitName: 'Unit 3',
          lessonTitle: 'Part B',
          pageNo: 7,
          sectionCode: 'B',
          sectionTitle: 'Part B',
          readEnabled: false,
          reciteEnabled: true,
        },
      ],
    );
    expect(merged).toHaveLength(2);
    expect(merged[1]).toMatchObject({
      lessonId: '9',
      textbookId: null,
      textbookName: '六年级上册',
      unitName: 'Unit 3',
      lessonTitle: 'Part B',
    });
  });
});
