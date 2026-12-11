package cn.fish.cloud.classbuddy.webapp.summary.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 周汇总详情中的课文响应。
 */
@Getter
@Setter
public class SummaryLessonResponse {

    /** 快照 id */
    private Long lessonSnapshotId;

    /** 课文标题 */
    private String title;

    /** 读任务 */
    private SummaryTaskResponse read = new SummaryTaskResponse();

    /** 背任务 */
    private SummaryTaskResponse recite = new SummaryTaskResponse();
}
