package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 发布作业命令。
 */
@Getter
@Setter
public class PublishHomeworkCommand {

    /** 目标班级 id 列表 */
    private List<Long> classIds;

    /** 课文 id 列表（按选择顺序） */
    private List<Long> lessonIds;

    /** 书写要求 */
    private String writingRequirement;

    /** 截止时间 */
    private LocalDateTime dueAt;
}
