/**
 * 学生侧课本 API。
 */
import { request } from './client';
import type { Textbook, TextbookDetail } from './types';

export const textbooksApi = {
  /** 课本列表；grade 可选 1~6，不传返回全部。 */
  list: (grade?: number) =>
    request<Textbook[]>('/api/v1/textbooks', { query: { grade } }),

  /** 课本详情与课文列表。 */
  lessons: (textbookId: string) =>
    request<TextbookDetail>(`/api/v1/textbooks/${textbookId}/lessons`),
};
