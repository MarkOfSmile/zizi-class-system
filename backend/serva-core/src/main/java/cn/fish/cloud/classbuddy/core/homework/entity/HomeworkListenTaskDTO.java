package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 听任务状态业务对象。
 */
@Getter
@Setter
public class HomeworkListenTaskDTO {

    /** 状态：0 未开始，1 进行中，2 已完成 */
    private Integer status;

    /** 有音频课文的听力状态 */
    private List<ListenLessonStateDTO> lessons = new ArrayList<>();
}
