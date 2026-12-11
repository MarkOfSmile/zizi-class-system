package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 听力进度上报响应。
 */
@Getter
@Setter
public class ListenProgressResponse {

    /** 当前课文听力状态 */
    private ListenLessonStateResponse lesson;

    /** 听任务整体状态 */
    private HomeworkListenTaskResponse task;
}
