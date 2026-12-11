package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 读/背任务逐句结果响应。
 */
@Getter
@Setter
public class HomeworkTaskResultsResponse {

    /** 任务类型 */
    private Integer taskType;

    /** 任务状态 */
    private HomeworkTaskResponse task;

    /** 各课文结果 */
    private List<LessonTaskResultResponse> lessons = new ArrayList<>();
}
