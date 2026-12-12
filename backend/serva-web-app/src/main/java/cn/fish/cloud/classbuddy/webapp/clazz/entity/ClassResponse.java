package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 班级摘要响应。
 */
@Getter
@Setter
public class ClassResponse {

    /** 班级 id */
    private Long id;

    /** 班级名称 */
    private String name;

    /** 邀请码 */
    private String inviteCode;

    /** 成员总数（含占位） */
    private long memberCount;

    /** 已加入人数 */
    private long joinedCount;

    /** 学生待完成作业数 */
    private long pendingHomeworkCount;

    /** 最近周汇总状态 */
    private Integer latestSummaryStatus;

    /** 当前查看者是否班级创建者 */
    private boolean owner;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
