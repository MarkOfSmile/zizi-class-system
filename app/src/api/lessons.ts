/**
 * 学生侧课文与示范音频 API。
 */
import { API_BASE, getAuthToken, request } from './client';
import type { LessonDetail } from './types';

export interface LessonAudioSource {
  uri: string;
  headers: Record<string, string>;
}

export const lessonsApi = {
  /** 课文详情与句子时间轴。 */
  detail: (id: string) => request<LessonDetail>(`/api/v1/lessons/${id}`),

  /** 示范音频流地址；原生播放器按 Bearer 请求，Web 端由调用方 fetch 转 blob。 */
  audioSource: (id: string): LessonAudioSource => {
    const token = getAuthToken();
    return {
      uri: `${API_BASE}/api/v1/lessons/${id}/audio`,
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    };
  },
};
