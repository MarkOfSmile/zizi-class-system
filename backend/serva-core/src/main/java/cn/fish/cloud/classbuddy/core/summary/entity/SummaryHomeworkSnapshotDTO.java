package cn.fish.cloud.classbuddy.core.summary.entity;

import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkListenTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总详情中单次作业快照；写任务查询时实时补。
 */
@Getter
@Setter
public class SummaryHomeworkSnapshotDTO {

    /** 作业 id */
    private Long homeworkId;

    /** 作业名称 */
    private String title;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 听任务 */
    private HomeworkListenTaskDTO listen = new HomeworkListenTaskDTO();

    /** 课文读/背详情 */
    private List<SummaryLessonSnapshotDTO> lessons = new ArrayList<>();

    /** 写任务（不进入快照，查询时实时补） */
    private HomeworkWritingDTO writing;
}
