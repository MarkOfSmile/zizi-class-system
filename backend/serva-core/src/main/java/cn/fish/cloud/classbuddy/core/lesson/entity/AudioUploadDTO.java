package cn.fish.cloud.classbuddy.core.lesson.entity;

/**
 * 示范音频上传结果。
 *
 * @param lesson         上传后的管理端课文详情
 * @param estimatedCount 使用字符占比兜底估算的句子数；0 表示全部由停顿定位
 */
public record AudioUploadDTO(AdminLessonDTO lesson, int estimatedCount) {
}
