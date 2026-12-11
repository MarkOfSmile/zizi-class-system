package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 听力进度上报结果。
 */
@Getter
@Setter
public class ListenProgressResultDTO {

    /** 当前课文听力状态 */
    private ListenLessonStateDTO lesson;

    /** 听任务整体状态 */
    private HomeworkListenTaskDTO task;
}
