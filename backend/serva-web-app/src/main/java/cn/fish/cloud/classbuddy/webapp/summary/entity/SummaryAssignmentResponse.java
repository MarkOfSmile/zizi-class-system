package cn.fish.cloud.classbuddy.webapp.summary.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 周汇总学生详情中的单次作业读/背响应。
 */
@Getter
@Setter
public class SummaryAssignmentResponse {

    /** 作业 id */
    private Long assignmentId;

    /** 作业名称 */
    private String title;

    /** 读：1 ✓，0 ×，2 — */
    private Integer readStatus;

    /** 背：1 ✓，0 ×，2 — */
    private Integer reciteStatus;

    /** 读已完成板块数 */
    private Integer readDone;

    /** 选读板块总数 */
    private Integer readTotal;

    /** 背已达标板块数 */
    private Integer reciteDone;

    /** 选背板块总数 */
    private Integer reciteTotal;
}
