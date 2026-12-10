/**
 * 朗读记录 API。
 */
import { request, requestPage } from './client';
import type {
  CreateReadingRecordRequest,
  ReadingRecordAggregate,
  ReadingRecordDetail,
  ReadingRecordSummary,
} from './types';

export const recordsApi = {
  /** 提交本次练习的句子快照，服务端计算总分并落库。 */
  create: (body: CreateReadingRecordRequest) =>
    request<ReadingRecordDetail>('/api/v1/reading-records', { method: 'POST', body }),

  /** 当前用户按课文聚合的练习概览。 */
  summary: () => request<ReadingRecordAggregate[]>('/api/v1/reading-records/summary'),

  /** 某课文的历史练习分页列表。 */
  list: (lessonId: string, pageNum = 1, pageSize = 20) =>
    requestPage<ReadingRecordSummary>('/api/v1/reading-records', {
      query: { lessonId, pageNum, pageSize },
    }),

  /** 单次记录详情（含句子快照）。 */
  detail: (id: string) => request<ReadingRecordDetail>(`/api/v1/reading-records/${id}`),
};
