export interface PageParam {
  pageNumber: number;
  pageSize: number;
  total: number;
  totalPage: number;
}

export interface ResponseResult<T> {
  code: string;
  message: string;
  traceId?: string | null;
  data: T;
  pageParam?: PageParam | null;
}

export interface PageResult<T> {
  records: T[];
  pageParam: PageParam;
}

export interface AdminSession {
  token: string;
  expiresAt: number;
  username: string;
}

export interface LoginResult {
  token: string;
  expiresIn: number;
  username: string;
}

export interface AdminUser {
  id: string;
  phone: string;
  nickname: string;
  memberNames: string | null;
  admin: boolean;
  teacher: boolean;
  teacherClassCount: number;
  studentClassCount: number;
  createdAt: string;
}

export interface AdminUserDetail extends AdminUser {
  studentClassNames: string[];
  teacherClassNames: string[];
}

export interface AdminClass {
  id: string;
  name: string;
  teacherId: string;
  teacherPhone: string;
  teacherNickname: string;
  inviteCode: string;
  memberCount: number;
  joinedCount: number;
  createdAt: string;
}

export interface AdminClassMember {
  id: string;
  userId?: string | null;
  displayName: string;
  joined: boolean;
  joinedAt?: string | null;
  phone?: string | null;
  nickname?: string | null;
}

export interface AdminClassTeacher {
  userId: string;
  phone?: string | null;
  nickname?: string | null;
  owner: boolean;
}

export interface AdminClassDetail extends AdminClass {
  teachers: AdminClassTeacher[];
  members: AdminClassMember[];
  textbooks: ClassTextbook[];
}

export interface ClassTextbook {
  id: string;
  name: string;
  grade: number;
  semester: number;
  unitCount: number;
  lessonCount: number;
  importedAt?: string | null;
}

export interface Textbook {
  id: string;
  name: string;
  grade: number;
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

export interface TextbookDetail extends Textbook {
  lessons: LessonSummary[];
}

export interface LessonSentence {
  id: string;
  seq: number;
  text: string;
  startMs: number | null;
  endMs: number | null;
}

export interface AdminLesson {
  id: string;
  textbookId: string;
  textbookName: string;
  unitName: string;
  title: string;
  sentenceCount: number;
  audioReady: boolean;
  audioDurationMs: number | null;
  sentences: LessonSentence[];
  audioFileName?: string | null;
  audioSize?: string | null;
  audioContentType?: string | null;
  audioUploadedAt?: string | null;
}

export interface AdminLessonAudio extends AdminLesson {
  estimatedCount: number;
}

export interface SaveLessonRequest {
  unitName: string;
  title: string;
  content: string;
  sentences: Array<{ id?: string; text: string }>;
}

export interface SaveTimingsRequest {
  timings: Array<{ sentenceId: string; startMs: number; endMs: number }>;
}
