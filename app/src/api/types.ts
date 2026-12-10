/**
 * class-system 后端契约类型。
 *
 * <p>后端所有 Long 主键统一序列化为字符串，避免 JavaScript 精度丢失。</p>
 */

export interface User {
  id: string;
  phone: string;
  nickname?: string;
  createdAt?: string;
  /** 是否管理员；仅后端 users/me 与登录响应返回。 */
  admin?: boolean;
}

export interface LoginResult {
  token: string;
  expiresIn: number;
  user: User;
}

export interface Note {
  id: string;
  title: string;
  content: string;
  attachmentId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface NoteInput {
  title: string;
  content: string;
  attachmentId?: string;
}

export interface PageParam {
  pageNumber: number;
  pageSize: number;
  total: number;
  totalPage: number;
}

/* -------------------------------------------------------------------------- */
/* 朗读课本：学生侧                                                            */
/* -------------------------------------------------------------------------- */

export interface Textbook {
  id: string;
  name: string;
  /** 年级 1~6 */
  grade: number;
  /** 册次 1 上册 / 2 下册 */
  semester: number;
  unitCount: number;
  lessonCount: number;
}

export interface LessonSummary {
  id: string;
  unitName: string;
  unitSort: number;
  title: string;
  sentenceCount: number;
  audioReady: boolean;
}

/** 课本详情：课本字段 + 课文列表（按单元/录入顺序）。 */
export interface TextbookDetail extends Textbook {
  lessons: LessonSummary[];
}

export interface LessonSentence {
  id: string;
  seq: number;
  text: string;
  /** 示范音频起止毫秒；未定位时为 null */
  startMs: number | null;
  endMs: number | null;
}

export interface LessonDetail {
  id: string;
  textbookId: string;
  textbookName: string;
  unitName: string;
  title: string;
  sentenceCount: number;
  audioReady: boolean;
  audioDurationMs: number | null;
  sentences: LessonSentence[];
}

/** 管理端课文详情：附加示范音频元数据。 */
export interface AdminLessonDetail extends LessonDetail {
  audioFileName?: string;
  /** 后端 Long 序列化为字符串 */
  audioSize?: string;
  audioContentType?: string;
  audioUploadedAt?: string;
}

export type WordIssueType = 'MISREAD' | 'MISSING' | 'EXTRA';

export interface WordIssue {
  word: string;
  type: WordIssueType;
}

export interface SpeechEvaluation {
  score: number;
  errorWords: WordIssue[];
}

export interface ReadingRecordSummary {
  id: string;
  totalScore: number;
  practicedCount: number;
  totalCount: number;
  completed: boolean;
  practicedAt: string;
}

export interface SnapshotSentence {
  seq: number;
  text: string;
  score: number;
  errorWords: WordIssue[];
}

export interface ReadingRecordDetail extends ReadingRecordSummary {
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  sentences: SnapshotSentence[];
}

export interface ReadingRecordAggregate {
  lessonId: string;
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  lastScore: number;
  practiceCount: number;
  lastPracticedAt: string;
}

/* -------------------------------------------------------------------------- */
/* 朗读课本：请求体                                                            */
/* -------------------------------------------------------------------------- */

export interface SaveTextbookRequest {
  grade: number;
  semester: number;
}

export interface LessonSentenceInput {
  /** 编辑前的句子 id；用于后端保留时间轴 */
  id?: string;
  text: string;
}

export interface SaveLessonRequest {
  unitName: string;
  title: string;
  content: string;
  sentences: LessonSentenceInput[];
}

export interface SaveTimingsRequest {
  timings: {
    sentenceId: string;
    startMs: number;
    endMs: number;
  }[];
}

export interface CreateReadingRecordRequest {
  lessonId: string;
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  totalCount: number;
  sentences: SnapshotSentence[];
}
