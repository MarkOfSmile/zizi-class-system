package cn.fish.cloud.classbuddy.core.audio.entity;

/**
 * 单句在示范音频中的起止时间。
 *
 * @param startMs 起始毫秒
 * @param endMs   结束毫秒
 */
public record SentenceTiming(int startMs, int endMs) {
}