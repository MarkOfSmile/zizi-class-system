package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 班级摘要业务对象。
 */
@Getter
@Setter
public class ClassSummaryDTO {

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

    /** 学生待完成作业数；老师侧为 0 */
    private long pendingHomeworkCount;

    /** 最近周汇总状态：0 更新中，1 已定稿，空表示无汇总 */
    private Integer latestSummaryStatus;

    /** 当前查看者是否班级创建者 */
    private boolean owner;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
