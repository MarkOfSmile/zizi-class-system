package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 听任务状态响应。
 */
@Getter
@Setter
public class HomeworkListenTaskResponse {

    /** 状态：0 未开始，1 进行中，2 已完成 */
    private Integer status;

    /** 课文听力状态 */
    private List<ListenLessonStateResponse> lessons = new ArrayList<>();
}
