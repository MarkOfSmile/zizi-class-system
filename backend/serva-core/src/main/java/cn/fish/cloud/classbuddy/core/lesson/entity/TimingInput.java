package cn.fish.cloud.classbuddy.core.lesson.entity;

/**
 * 单句时间轴输入。
 *
 * @param sentenceId 句子 id
 * @param startMs    起始毫秒
 * @param endMs      结束毫秒
 */
public record TimingInput(Long sentenceId, Integer startMs, Integer endMs) {
}
