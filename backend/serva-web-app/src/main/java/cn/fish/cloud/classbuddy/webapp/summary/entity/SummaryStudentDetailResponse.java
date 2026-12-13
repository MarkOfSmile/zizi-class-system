package cn.fish.cloud.classbuddy.webapp.summary.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总学生详情响应。
 */
@Getter
@Setter
public class SummaryStudentDetailResponse {

    /** 成员 id */
    private Long memberId;

    /** 显示姓名 */
    private String displayName;

    /** 周一日期 */
    private LocalDate weekStart;

    /** 周日日期 */
    private LocalDate weekEnd;

    /** 听：固定 2 —（周汇总不再统计听） */
    private Integer listenStatus;

    /** 读状态 */
    private Integer readStatus;

    /** 背状态 */
    private Integer reciteStatus;

    /** 本周作业读/背详情 */
    private List<SummaryAssignmentResponse> assignments = new ArrayList<>();
}
