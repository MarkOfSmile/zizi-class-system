package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 老师查看学生单次作业提交详情响应。
 */
@Getter
@Setter
public class ClassStudentHomeworkResponse {

    /** 作业 id */
    private Long homeworkId;

    /** 作业名称 */
    private String title;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 听任务状态 */
    private HomeworkListenTaskResponse listen;

    /** 读任务状态与逐句结果 */
    private HomeworkTaskResultsResponse read;

    /** 背任务状态与逐句结果 */
    private HomeworkTaskResultsResponse recite;

    /** 书写任务与照片 */
    private HomeworkWritingResponse writing;
}
