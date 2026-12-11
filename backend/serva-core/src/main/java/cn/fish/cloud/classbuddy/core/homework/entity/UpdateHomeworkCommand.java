package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 修改作业命令（目标班级不可更换）。
 */
@Getter
@Setter
public class UpdateHomeworkCommand {

    /** 课文 id 列表（按选择顺序） */
    private List<Long> lessonIds;

    /** 书写要求 */
    private String writingRequirement;

    /** 截止时间 */
    private LocalDateTime dueAt;
}
