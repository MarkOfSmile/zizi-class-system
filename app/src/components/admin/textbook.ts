/**
 * 课本年级、册次与自动命名规则。
 */
export interface TextbookOption {
  value: number;
  label: string;
}

export const GRADE_OPTIONS: TextbookOption[] = [
  { value: 1, label: '一年级' },
  { value: 2, label: '二年级' },
  { value: 3, label: '三年级' },
  { value: 4, label: '四年级' },
  { value: 5, label: '五年级' },
  { value: 6, label: '六年级' },
];

export const SEMESTER_OPTIONS: TextbookOption[] = [
  { value: 1, label: '上册' },
  { value: 2, label: '下册' },
];

const GRADE_NAMES: Record<number, string> = {
  1: '一年级',
  2: '二年级',
  3: '三年级',
  4: '四年级',
  5: '五年级',
  6: '六年级',
};

const SEMESTER_NAMES: Record<number, string> = {
  1: '上册',
  2: '下册',
};

/** 年级+册次生成课本名称；任一未选返回空字符串。 */
export function textbookName(grade: number | null, semester: number | null): string {
  if (grade === null || semester === null) {
    return '';
  }
  const gradeName = GRADE_NAMES[grade];
  const semesterName = SEMESTER_NAMES[semester];
  if (!gradeName || !semesterName) {
    return '';
  }
  return `${gradeName}${semesterName}`;
}
