package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 修改作业请求：目标班级不可更换。
 */
@Getter
@Setter
public class HomeworkUpdateRequest {

    /** 课文选择 */
    private List<HomeworkLessonItemRequest> lessons;

    /** 书写要求 */
    private String writingRequirement;

    /** 截止时间 */
    private LocalDateTime dueAt;
}
