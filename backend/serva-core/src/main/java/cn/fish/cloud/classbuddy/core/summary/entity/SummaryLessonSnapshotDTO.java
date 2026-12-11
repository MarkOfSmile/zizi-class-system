package cn.fish.cloud.classbuddy.core.summary.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 周汇总详情中单篇课文快照。
 */
@Getter
@Setter
public class SummaryLessonSnapshotDTO {

    /** 快照 id */
    private Long lessonSnapshotId;

    /** 课文标题 */
    private String title;

    /** 读任务 */
    private SummaryTaskSnapshotDTO read = new SummaryTaskSnapshotDTO();

    /** 背任务 */
    private SummaryTaskSnapshotDTO recite = new SummaryTaskSnapshotDTO();
}
