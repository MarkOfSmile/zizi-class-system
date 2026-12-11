package cn.fish.cloud.classbuddy.webapp.summary.entity;

import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkListenTaskResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkWritingResponse;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总详情中的作业响应。
 */
@Getter
@Setter
public class SummaryHomeworkResponse {

    /** 作业 id */
    private Long homeworkId;

    /** 作业名称 */
    private String title;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 听任务 */
    private HomeworkListenTaskResponse listen = new HomeworkListenTaskResponse();

    /** 课文读/背详情 */
    private List<SummaryLessonResponse> lessons = new ArrayList<>();

    /** 写任务（实时） */
    private HomeworkWritingResponse writing = new HomeworkWritingResponse();
}
