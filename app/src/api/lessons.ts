/**
 * 学生侧课文与示范音频 API。
 */
import { ensureTextCache } from '../offline/resourceCache';
import { request } from './client';
import type { AudioLink, LessonDetail } from './types';

/**
 * 示范音频的版本与签名直链；播放前由 offline 音频缓存按需调用。
 *
 * <p>页面把它包成播放源：{@code { audioVersion: lesson.audioVersion ?? lesson.id, loadLink: () => fetchLessonAudio(id) }}；
 * loadLink 直接返回本接口结果即可（含 size、contentType、fileName），缓存命中时不会调用本接口。</p>
 */
export function fetchLessonAudio(lessonId: string): Promise<AudioLink> {
  return request<AudioLink>(`/api/v1/lessons/${lessonId}/audio`);
}

export const lessonsApi = {
  /** 课文详情与句子时间轴；走文字缓存，版本一致时不重复请求。 */
  detail: (id: string) => ensureTextCache(
    'lesson-detail',
    id,
    () => request<LessonDetail>(`/api/v1/lessons/${id}`),
  ),

  fetchAudio: fetchLessonAudio,
};
