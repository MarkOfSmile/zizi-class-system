package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生其它作业：说明、附件、批改结果与截止状态。
 */
@Getter
@Setter
public class AssignmentOtherDTO {

    /** 作业 id */
    private Long assignmentId;

    /** 状态：0 未提交，1 待批改，2 通过，3 不通过 */
    private int status;

    /** 学生说明（0~500 字） */
    private String note;

    /** 老师人工分（0~100） */
    private Integer manualScore;

    /** 提交时间 */
    private LocalDateTime submittedAt;

    /** 批改时间 */
    private LocalDateTime gradedAt;

    /** 附件（按排序） */
    private List<AssignmentOtherFileDTO> files = new ArrayList<>();

    /** 是否已过截止时间 */
    private boolean deadlinePassed;

    /** 当前是否可修改（截止前可改） */
    private boolean canModify;
}
