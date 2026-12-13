package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 班级作业统计摘要：目标作业数、待完成学生数与最近作业时间。
 */
@Getter
@Setter
public class AssignmentClassStatsDTO {

    /** 本班目标作业数 */
    private long assignmentCount;

    /** 存在待完成作业的学生数 */
    private long pendingCount;

    /** 最近一次作业发布时间；无作业时为 null */
    private LocalDateTime latestAssignmentAt;
}
