/**
 * 学生班级作业 API：首页聚合、作业详情、读/背整段录音与其它作业。
 */
import { request } from './client';
import type {
  AssignmentDetail,
  AssignmentOther,
  AssignmentOverview,
  AssignmentRecordingResult,
  AssignmentSectionRecordings,
  UploadGrant,
} from './types';

export const assignmentsApi = {
  /** 首页聚合：已加入班级、课本预览与跨班作业任务。 */
  overview: () => request<AssignmentOverview>('/api/v1/homeworks/overview'),

  /** 作业详情：页/块快照、读/背开关与其它作业说明。 */
  detail: (assignmentId: string) =>
    request<AssignmentDetail>(`/api/v1/homeworks/${assignmentId}`),

  /** 本人在某板块的读/背录音与报告；不传 mode 时后端优先返回读模式。 */
  sectionRecordings: (assignmentId: string, sectionId: string, mode?: 1 | 2) =>
    request<AssignmentSectionRecordings>(
      `/api/v1/homeworks/${assignmentId}/sections/${sectionId}/recordings${mode ? `?mode=${mode}` : ''}`,
    ),

  /** 上报一次整段评测结果；服务器解析、存储并返回最新读/背状态。 */
  submitRecording: (
    assignmentId: string,
    sectionId: string,
    body: { mode: 1 | 2; result: unknown },
  ) =>
    request<AssignmentRecordingResult>(
      `/api/v1/homeworks/${assignmentId}/sections/${sectionId}/recordings`,
      { method: 'POST', body },
    ),

  /** 其它作业状态、附件与提交信息。 */
  other: (assignmentId: string) =>
    request<AssignmentOther>(`/api/v1/homeworks/${assignmentId}/other`),

  /** 申请其它作业附件直传凭证。 */
  requestOtherUpload: (
    assignmentId: string,
    file: { fileName: string; contentType: string; size: number },
  ) =>
    request<UploadGrant>(`/api/v1/homeworks/${assignmentId}/other/uploads`, {
      method: 'POST',
      body: file,
    }),

  /** 直传完成后登记附件。 */
  completeOtherUpload: (assignmentId: string, uploadToken: string) =>
    request<AssignmentOther>(`/api/v1/homeworks/${assignmentId}/other/files`, {
      method: 'POST',
      body: { uploadToken },
    }),

  /** 删除附件。 */
  deleteOtherFile: (assignmentId: string, fileId: string) =>
    request<AssignmentOther>(`/api/v1/homeworks/${assignmentId}/other/files/${fileId}`, {
      method: 'DELETE',
    }),

  /** 提交其它作业；0 附件也可以提交，截止前可重复提交。 */
  submitOther: (assignmentId: string, note: string) =>
    request<AssignmentOther>(`/api/v1/homeworks/${assignmentId}/other/submit`, {
      method: 'POST',
      body: { note },
    }),
};
