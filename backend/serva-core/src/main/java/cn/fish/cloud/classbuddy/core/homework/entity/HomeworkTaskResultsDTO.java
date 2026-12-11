package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 读/背任务逐句结果业务对象。
 */
@Getter
@Setter
public class HomeworkTaskResultsDTO {

    /** 任务类型：2 读，3 背 */
    private Integer taskType;

    /** 任务状态 */
    private HomeworkTaskDTO task;

    /** 各课文逐句结果 */
    private List<LessonTaskResultDTO> lessons = new ArrayList<>();
}
