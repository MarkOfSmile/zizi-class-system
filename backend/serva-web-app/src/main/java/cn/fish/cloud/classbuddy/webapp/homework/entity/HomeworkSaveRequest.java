package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 发布作业请求。
 */
@Getter
@Setter
public class HomeworkSaveRequest {

    /** 目标班级 id */
    private List<Long> classIds;

    /** 课文选择 */
    private List<HomeworkLessonItemRequest> lessons;

    /** 书写要求 */
    private String writingRequirement;

    /** 截止时间 */
    private LocalDateTime dueAt;
}
