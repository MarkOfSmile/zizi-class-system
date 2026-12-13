package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 班级成员在单次可见作业下的读/背/其它状态。
 */
@Getter
@Setter
public class MemberAssignmentStatusDTO {

    /** 作业 id */
    private Long assignmentId;

    /** 作业名称 */
    private String title;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 读已完成板块数 */
    private int readSectionDone;

    /** 选读板块总数 */
    private int readSectionTotal;

    /** 背已达标板块数 */
    private int reciteSectionDone;

    /** 选背板块总数 */
    private int reciteSectionTotal;

    /** 其它作业状态：0 未提交，1 待批改，2 通过，3 不通过 */
    private int otherStatus;

    /** 其它作业人工分 */
    private Integer manualScore;

    /** 是否仍有待完成任务 */
    private boolean pending;
}
