package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 修改班级作业命令：目标班级与作业名称不可更换。
 */
@Getter
@Setter
public class UpdateAssignmentCommand {

    /** 选中的教材板块 */
    private List<AssignmentSectionSelection> sections;

    /** 读分数线（0~100，默认 60） */
    private Integer readScoreLine;

    /** 读有效次数（1~10，默认 1） */
    private Integer readValidCount;

    /** 背分数线（0~100，默认 60） */
    private Integer reciteScoreLine;

    /** 其它作业说明（0~500 字） */
    private String otherDescription;

    /** 其它作业统计标签（最多 5 个） */
    private List<String> otherTags;

    /** 截止时间 */
    private LocalDateTime dueAt;
}
