package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 单次作业下的班级学生完成状态。
 */
@Getter
@Setter
public class AssignmentStudentDTO {

    /** 学生用户 id */
    private Long userId;

    /** 班级成员 id */
    private Long memberId;

    /** 班内显示姓名 */
    private String displayName;

    /** 是否已加入 */
    private boolean joined;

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
