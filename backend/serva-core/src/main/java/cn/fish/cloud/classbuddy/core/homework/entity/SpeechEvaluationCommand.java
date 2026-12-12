package cn.fish.cloud.classbuddy.core.homework.entity;

/**
 * 作业单句评测结果上报命令。
 *
 * @param taskType         任务类型：2 读，3 背
 * @param lessonSnapshotId 课文快照 id
 * @param seq              句序
 * @param rawResult        端侧评测结果 JSON；为空或超过 32KB 由评测服务拒绝
 */
public record SpeechEvaluationCommand(Integer taskType, Long lessonSnapshotId, Integer seq, String rawResult) {
}
