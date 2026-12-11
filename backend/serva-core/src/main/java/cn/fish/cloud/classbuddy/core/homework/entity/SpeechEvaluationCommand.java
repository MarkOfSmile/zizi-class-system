package cn.fish.cloud.classbuddy.core.homework.entity;

import java.nio.file.Path;

/**
 * 作业单句评测命令。
 *
 * @param taskType         任务类型：2 读，3 背
 * @param lessonSnapshotId 课文快照 id
 * @param seq              句序
 * @param referenceText    客户端参考文本；为空时使用快照文本
 * @param sourceAudio      录音临时文件
 * @param originalFileName 原始文件名
 * @param contentType      原始 Content-Type
 * @param size             文件大小（字节）
 */
public record SpeechEvaluationCommand(
        Integer taskType,
        Long lessonSnapshotId,
        Integer seq,
        String referenceText,
        Path sourceAudio,
        String originalFileName,
        String contentType,
        long size) {
}
