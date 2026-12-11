package cn.fish.cloud.classbuddy.webapp.summary.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总学生行响应。
 */
@Getter
@Setter
public class SummaryRowResponse {

    /** 成员 id */
    private Long memberId;

    /** 显示姓名 */
    private String displayName;

    /** 听：1 ✓，0 ×，2 — */
    private Integer listenStatus;

    /** 读状态 */
    private Integer readStatus;

    /** 背状态 */
    private Integer reciteStatus;

    /** 纠正内容 */
    private List<SummaryCorrectionResponse> corrections = new ArrayList<>();

    /** 排序 */
    private Integer sortOrder;
}
