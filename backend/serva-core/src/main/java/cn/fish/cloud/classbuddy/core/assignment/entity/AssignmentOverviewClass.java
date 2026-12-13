package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 学生首页已加入班级及待完成作业数。
 */
@Getter
@Setter
public class AssignmentOverviewClass {

    /** 班级 id */
    private Long id;

    /** 班级名称 */
    private String name;

    /** 待完成作业数 */
    private long pendingCount;
}
