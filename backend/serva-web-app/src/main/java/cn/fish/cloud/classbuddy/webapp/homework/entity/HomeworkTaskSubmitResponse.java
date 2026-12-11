package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 读/背任务提交响应。
 */
@Getter
@Setter
public class HomeworkTaskSubmitResponse {

    /** 提交后的任务状态 */
    private HomeworkTaskResponse task;
}
