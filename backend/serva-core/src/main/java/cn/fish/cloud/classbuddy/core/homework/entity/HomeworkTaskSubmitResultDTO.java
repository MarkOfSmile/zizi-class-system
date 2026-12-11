package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 读/背任务提交结果。
 */
@Getter
@Setter
public class HomeworkTaskSubmitResultDTO {

    /** 提交后的任务状态 */
    private HomeworkTaskDTO task;
}
