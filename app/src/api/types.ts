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
  /** 是否老师；仅后端 users/me 与登录响应返回。 */
  teacher?: boolean;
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
  /** 音频版本：当前示范音频文件 id；替换音频即变化，用于端侧缓存 */
  audioVersion?: string;
  audioDurationMs: number | null;
  sentences: LessonSentence[];
}

/* -------------------------------------------------------------------------- */
/* 存储直链与直传                                                              */
/* -------------------------------------------------------------------------- */

/** 带时效的签名直链；不写入本地持久存储。 */
export interface SignedLink {
  /** 对象存储为绝对地址；本地磁盘模式以 /api/v1/storage/ 开头 */
  url: string;
  /** 过期时间（epoch 毫秒）；后端 Long 序列化为字符串 */
  expiresAt: string;
}

/** 示范音频的版本与签名直链。 */
export interface AudioLink extends SignedLink {
  audioVersion: string;
  /** 音频字节数；后端 Long 序列化为字符串 */
  size: string;
  contentType: string | null;
  durationMs: number | null;
  fileName: string | null;
}

/** 上传登记凭证：客户端按 url 直传后携 uploadToken 登记。 */
export interface UploadGrant extends SignedLink {
  uploadToken: string;
  /** 固定为 PUT */
  method: string;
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

export interface CreateReadingRecordRequest {
  lessonId: string;
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  totalCount: number;
  sentences: SnapshotSentence[];
}

/* -------------------------------------------------------------------------- */
/* 班级朗读作业                                                                */
/* -------------------------------------------------------------------------- */

export interface ClassSummary {
  id: string;
  name: string;
  inviteCode: string;
  /** 成员总数（含占位），后端 Long 序列化为字符串 */
  memberCount: string;
  joinedCount: string;
  pendingHomeworkCount: string;
  /** 最近周汇总状态：0 更新中，1 已定稿，null 无汇总 */
  latestSummaryStatus?: number | null;
  /** 当前查看者是否班级创建者 */
  owner?: boolean;
  createdAt?: string;
}

export interface ClassMember {
  id: string;
  userId?: string | null;
  displayName: string;
  joined: boolean;
  joinedAt?: string | null;
  /** 是否存在待完成作业；未加入为 false */
  pendingHomework?: boolean;
}

export interface ClassTeacher {
  userId: string;
  displayName: string;
  phone: string;
  owner: boolean;
}

export type ClassJoinStatus = 'NONE' | 'PENDING' | 'JOINED' | 'TEACHER';

/** 学生按名称搜索到的班级条目。 */
export interface ClassSearchItem {
  id: string;
  name: string;
  teacherName: string;
  /** 成员总数（含占位），后端 Long 序列化为字符串 */
  memberCount: string;
  /** 已加入人数，后端 Long 序列化为字符串 */
  joinedCount: string;
  joinStatus: ClassJoinStatus;
  createdAt?: string;
}

/** 入班申请：status 0 待处理、1 已同意、2 已拒绝。 */
export interface JoinRequest {
  id: string;
  classId: string;
  className?: string | null;
  userId?: string | null;
  displayName: string;
  phone?: string | null;
  nickname?: string | null;
  status: number;
  createdAt?: string;
  reviewedAt?: string | null;
}

export interface JoinApplyRequest {
  classId: string;
  displayName: string;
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

export interface ClassDetail extends ClassSummary {
  teachers: ClassTeacher[];
  members: ClassMember[];
  /** 待处理的入班申请（仅老师详情返回） */
  joinRequests?: JoinRequest[];
  /** 班级已导入课本 */
  textbooks?: ClassTextbook[];
  /** 后端 Long 序列化为字符串 */
  assignmentCount: string;
  pendingCount: string;
  latestAssignmentAt: string | null;
}

export interface AddMemberByPhoneResult {
  type: 'teacher' | 'student';
  teacher?: ClassTeacher | null;
  member?: ClassMember | null;
}

export interface JoinPreview {
  classId: string;
  className: string;
  placeholders: ClassMember[];
}

export interface JoinClassResult {
  classId: string;
  className: string;
  member: ClassMember;
}

export interface HomeworkSentenceSnapshot {
  seq: number;
  text: string;
  startMs: number | null;
  endMs: number | null;
}

export interface HomeworkLessonSnapshot {
  id: string;
  lessonId?: string | null;
  textbookName: string;
  unitName: string;
  title: string;
  sort: number;
  audioReady: boolean;
  /** 音频版本：发布/修改时原课文的音频文件 id；用于端侧缓存 */
  audioVersion?: string;
  audioDurationMs: number | null;
  sentences: HomeworkSentenceSnapshot[];
}

export interface HomeworkTaskState {
  taskType?: number;
  status: number;
  submittedVersion?: number | null;
  submittedAt?: string | null;
  attemptedSentences: number;
  totalSentences: number;
}

export interface ListenLessonState {
  lessonSnapshotId: string;
  title: string;
  listenedMs: number;
  completed: boolean;
}

export interface HomeworkListenState {
  status: number;
  lessons: ListenLessonState[];
}

export interface WritingPhoto {
  id: string;
  fileName: string;
  contentType: string;
  /** 后端 Long 序列化为字符串 */
  size: string;
  sort: number;
  /** 带时效的签名直链；过期后重新拉详情取新地址 */
  url: string;
  /** 直链过期时间（epoch 毫秒）；后端 Long 序列化为字符串 */
  expiresAt: string;
}

export interface HomeworkWritingState {
  status: number;
  submittedAt?: string | null;
  gradedAt?: string | null;
  photos: WritingPhoto[];
}

export interface PendingWriting {
  homeworkId: string;
  homeworkTitle: string;
  classId: string;
  className: string;
  memberId: string;
  studentName: string;
  submittedAt?: string | null;
}

export interface PendingWritingCount {
  /** 后端 Long 序列化为字符串 */
  count: string;
}

export interface TeacherWritingDetail extends PendingWriting {
  writing: HomeworkWritingState;
}

export interface ClassStudentHomework {
  homeworkId: string;
  title: string;
  publishedAt: string;
  dueAt: string;
  listen: HomeworkListenState;
  read: HomeworkTaskResults;
  recite: HomeworkTaskResults;
  writing: HomeworkWritingState;
}

export interface ClassStudentDetail {
  classId: string;
  className: string;
  memberId: string;
  displayName: string;
  joined: boolean;
  joinedAt?: string | null;
  homeworks: ClassStudentHomework[];
}

export interface HomeworkSummary {
  id: string;
  classId: string;
  title: string;
  dueAt: string;
  publishedAt: string;
  listenStatus: number;
  readStatus: number;
  reciteStatus: number;
  writeStatus: number;
  hasListen: boolean;
  readAttempted: number;
  readTotal: number;
  reciteAttempted: number;
  reciteTotal: number;
}

export interface HomeworkDetail {
  id: string;
  classIds: string[];
  classNames: string[];
  title: string;
  dueAt: string;
  publishedAt: string;
  writingRequirement: string;
  lessons: HomeworkLessonSnapshot[];
  listen: HomeworkListenState;
  read: HomeworkTaskState;
  recite: HomeworkTaskState;
  writing: HomeworkWritingState;
}

export interface HomeworkClassBrief {
  id: string;
  name: string;
}

export interface HomeworkEditDetail {
  id: string;
  title: string;
  writingRequirement: string;
  dueAt: string;
  publishedAt: string;
  lessonVersion: number;
  classes: HomeworkClassBrief[];
  lessons: HomeworkLessonSnapshot[];
}

export interface SpeechWordStatus {
  word: string;
  status: 'CORRECT' | 'MISREAD' | 'MISSING';
}

export interface SentenceResult {
  seq: number;
  text: string;
  words: SpeechWordStatus[];
  problemWords: WordIssue[];
  bestWords: SpeechWordStatus[];
  bestProblemWords: WordIssue[];
  bestProblemCount: number | null;
  attempts: number | null;
  lastAttemptAt?: string | null;
}

export interface LessonTaskResult {
  lessonSnapshotId: string;
  title: string;
  sentences: SentenceResult[];
}

export interface HomeworkTaskResults {
  taskType: number;
  task: HomeworkTaskState;
  lessons: LessonTaskResult[];
}

export interface ListenProgressResult {
  lesson: ListenLessonState;
  task: HomeworkListenState;
}

export interface SummaryCorrection {
  kind: 'FLAG' | 'WORD';
  flag?: 'LISTEN_UNFINISHED' | 'UNFINISHED' | 'NOT_JOINED';
  word?: string;
  type?: WordIssueType;
}

export interface SummaryRow {
  memberId: string;
  displayName: string;
  listenStatus: number;
  readStatus: number;
  reciteStatus: number;
  corrections: SummaryCorrection[];
  sortOrder: number;
}

export interface WeeklySummary {
  id: string;
  classId: string;
  className: string;
  weekStart: string;
  weekEnd: string;
  status: number;
  lessonNames: string[];
  generatedAt: string;
  updatedAt: string;
  finalizedAt?: string | null;
  rows: SummaryRow[];
}

export interface SummaryTaskSnapshot {
  status: number;
  sentences: SentenceResult[];
}

export interface SummaryLessonSnapshot {
  lessonSnapshotId: string;
  title: string;
  read: SummaryTaskSnapshot;
  recite: SummaryTaskSnapshot;
}

export interface SummaryHomeworkSnapshot {
  homeworkId: string;
  title: string;
  dueAt: string;
  listen: HomeworkListenState;
  lessons: SummaryLessonSnapshot[];
  writing: HomeworkWritingState;
}

export interface SummaryAssignmentSnapshot {
  assignmentId: string;
  title: string;
  readStatus: number;
  reciteStatus: number;
  readDone: number;
  readTotal: number;
  reciteDone: number;
  reciteTotal: number;
}

export interface SummaryStudentDetail {
  memberId: string;
  displayName: string;
  weekStart: string;
  weekEnd: string;
  listenStatus: number;
  readStatus: number;
  reciteStatus: number;
  assignments: SummaryAssignmentSnapshot[];
}

export interface CreateClassRequest {
  name: string;
}

export interface JoinClassRequest {
  inviteCode: string;
  displayName?: string;
  claimedMemberId?: string;
}

export interface PublishHomeworkRequest {
  classIds: string[];
  lessons: { lessonId: string }[];
  writingRequirement: string;
  dueAt: string;
}

export interface UpdateHomeworkRequest {
  lessons: { lessonId: string }[];
  writingRequirement: string;
  dueAt: string;
}

/* -------------------------------------------------------------------------- */
/* 班级作业（页/块快照、整段录音、其它作业）                                    */
/* -------------------------------------------------------------------------- */

export interface AssignmentSentence {
  seq: number;
  lineNo: number;
  roleName: string | null;
  text: string;
  startMs: number | null;
  endMs: number | null;
}

export interface AssignmentSection {
  id: string;
  sourceLessonId: string;
  sourcePageId: string;
  sourceSectionId: string;
  sort: number;
  pageNo: number;
  sectionCode: string;
  sectionTitle: string;
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  boxX: number;
  boxY: number;
  boxW: number;
  boxH: number;
  readEnabled: boolean;
  reciteEnabled: boolean;
  text: string;
  sentences: AssignmentSentence[];
  sentenceCount: number;
  hasAudio: boolean;
  hasSentenceTiming: boolean;
  audioUrl: string | null;
  audioDurationMs: number | null;
  pageImageUrl: string | null;
  pageImageWidth: number | null;
  pageImageHeight: number | null;
  myReadValidCount: number | null;
  myReadCompleted: boolean | null;
  myRecitePassed: boolean | null;
}

export interface AssignmentPage {
  pageNo: number;
  pageImageUrl: string | null;
  pageImageWidth: number | null;
  pageImageHeight: number | null;
  sections: AssignmentSection[];
}

export interface AssignmentLesson {
  lessonId: string;
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  pages: AssignmentPage[];
}

export interface AssignmentDetail {
  id: string;
  title: string;
  classIds: string[];
  classNames: string[];
  readScoreLine: number;
  readValidCount: number;
  reciteScoreLine: number;
  otherDescription: string;
  otherTags: string[];
  dueAt: string;
  publishedAt: string;
  sections: AssignmentSection[];
  lessons: AssignmentLesson[];
  /** 其它作业状态：0 未提交，1 已提交 */
  otherStatus: number;
  readCompleted: boolean;
  reciteCompleted: boolean;
}

export interface AssignmentOverviewClass {
  id: string;
  name: string;
  /** 后端 Long 序列化为字符串 */
  pendingCount: string;
}

export interface AssignmentOverviewTask {
  type: 'READ' | 'RECITE' | 'OTHER';
  sectionId: string | null;
  pageNo: number | null;
  sectionCode: string | null;
  sectionTitle: string | null;
  readValidCount: number | null;
  readRequiredCount: number | null;
  completed: boolean | null;
  /** 其它作业状态：0 未提交，1 已提交 */
  otherStatus: number | null;
  description: string | null;
}

export interface AssignmentOverviewItem {
  assignmentId: string;
  classId: string;
  className: string;
  title: string;
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  dueAt: string;
  publishedAt: string;
  readSectionTotal: number;
  readSectionDone: number;
  reciteSectionTotal: number;
  reciteSectionDone: number;
  otherStatus: number;
  readScoreLine: number;
  reciteScoreLine: number;
  tasks: AssignmentOverviewTask[];
}

export interface AssignmentLessonSummary {
  lessonId: string;
  textbookId?: string | null;
  textbookName: string;
  grade?: number | null;
  semester?: number | null;
  unitName: string;
  unitSort?: number | null;
  lessonTitle: string;
  pageCount: number;
  sectionCount: number;
}

export interface AssignmentEdit {
  id: string;
  title: string;
  classIds: string[];
  classNames: string[];
  readScoreLine: number;
  readValidCount: number;
  reciteScoreLine: number;
  otherDescription: string;
  otherTags: string[];
  dueAt: string;
  publishedAt: string;
  sections: AssignmentSection[];
  lessons: AssignmentLesson[];
}

export interface AssignmentTextbookPreview {
  assignmentId: string;
  lessonId: string;
  textbookName: string;
  unitName: string;
  lessonTitle: string;
  pageNos: number[];
  pageCount: number;
  sectionId: string;
  sectionTitle: string;
  pageImageUrl: string | null;
}

export interface AssignmentOverview {
  classes: AssignmentOverviewClass[];
  textbook: AssignmentTextbookPreview | null;
  items: AssignmentOverviewItem[];
}

export interface SpeechPhoneReport {
  phone: string | null;
  referencePhone: string | null;
  accuracy: number | null;
  stress: number | null;
}

export interface SpeechWordReport {
  word: string | null;
  referenceWord: string | null;
  accuracy: number | null;
  fluency: number | null;
  matchTag: string | null;
  issue: string;
  phones: SpeechPhoneReport[];
}

export interface SpeechSentenceReport {
  seq: number;
  text: string;
  score: number;
  accuracy: number | null;
  fluency: number | null;
  completion: number | null;
  words: SpeechWordReport[];
  phones: SpeechPhoneReport[];
}

export interface SpeechReport {
  score: number;
  accuracy: number | null;
  fluency: number | null;
  completion: number | null;
  sentences: SpeechSentenceReport[];
  words: SpeechWordReport[];
}

export interface AssignmentRecording {
  id: string;
  mode: number;
  systemScore: number;
  teacherScore: number | null;
  currentScore: number;
  accuracy: number | null;
  fluency: number | null;
  completion: number | null;
  submittedAt: string;
  passed: boolean;
  report: SpeechReport | null;
}

export interface AssignmentRecordingResult {
  recording: AssignmentRecording;
  readValidCount: number;
  readRequiredCount: number;
  readCompleted: boolean;
  recitePassed: boolean;
  report: SpeechReport | null;
}

export interface AssignmentSectionRecordings {
  sectionId: string;
  mode: number;
  readValidCount: number;
  readRequiredCount: number;
  readCompleted: boolean;
  recitePassed: boolean;
  recordings: AssignmentRecording[];
}

export interface AssignmentOtherFile {
  id: string;
  fileId: string;
  fileName: string;
  contentType: string;
  size: number;
  sort: number;
  url: string | null;
}

export interface AssignmentOther {
  assignmentId: string;
  /** 0 未提交，1 已提交 */
  status: number;
  note: string;
  submittedAt: string | null;
  files: AssignmentOtherFile[];
  deadlinePassed: boolean;
  canModify: boolean;
}

export interface ClassAssignmentSummary {
  id: string;
  title: string;
  publishedAt: string;
  dueAt: string;
  lessonCount: number;
  sectionCount: number;
  readSectionCount: number;
  reciteSectionCount: number;
  studentCount: number;
  readCompletedCount: number;
  reciteCompletedCount: number;
  otherSubmittedCount: number;
  tags: string[];
}

export interface AssignmentStudent {
  userId: string;
  memberId: string;
  displayName: string;
  joined: boolean;
  readSectionDone: number;
  readSectionTotal: number;
  reciteSectionDone: number;
  reciteSectionTotal: number;
  otherStatus: number;
  pending: boolean;
}

export interface AssignmentStudentList {
  assignmentId: string;
  title: string;
  classId: string;
  className: string;
  publishedAt: string;
  dueAt: string;
  readScoreLine: number;
  readValidCount: number;
  reciteScoreLine: number;
  tags: string[];
  students: AssignmentStudent[];
}

export interface TeacherAssignmentSection {
  id: string;
  pageNo: number;
  sectionCode: string;
  sectionTitle: string;
  readEnabled: boolean;
  reciteEnabled: boolean;
  readValidCount: number;
  readRequiredCount: number;
  readCompleted: boolean;
  recitePassed: boolean;
  recordings: AssignmentRecording[];
}

export interface TeacherAssignmentStudent {
  assignmentId: string;
  title: string;
  classId: string;
  className: string;
  userId: string;
  memberId: string;
  displayName: string;
  sections: TeacherAssignmentSection[];
  other: AssignmentOther;
}

export interface OtherReportTag {
  name: string;
  count: number;
}

export interface OtherReportRow {
  userId: string;
  displayName: string;
  /** 0 未提交，1 已提交 */
  status: number;
  submittedAt: string | null;
}

export interface OtherReport {
  tags: OtherReportTag[];
  studentCount: number;
  submittedCount: number;
  rows: OtherReportRow[];
}

export interface MemberAssignmentStatus {
  assignmentId: string;
  title: string;
  publishedAt: string;
  dueAt: string;
  readSectionDone: number;
  readSectionTotal: number;
  reciteSectionDone: number;
  reciteSectionTotal: number;
  otherStatus: number;
  pending: boolean;
}

export interface PublishAssignmentRequest {
  classIds: string[];
  sections: { lessonId: string; pageId: string; sectionId: string; read: boolean; recite: boolean }[];
  readScoreLine: number;
  readValidCount: number;
  reciteScoreLine: number;
  otherDescription: string;
  otherTags: string[];
  dueAt: string;
}

export interface UpdateAssignmentRequest {
  sections: { lessonId: string; pageId: string; sectionId: string; read: boolean; recite: boolean }[];
  readScoreLine: number;
  readValidCount: number;
  reciteScoreLine: number;
  otherDescription: string;
  otherTags: string[];
  dueAt: string;
}
