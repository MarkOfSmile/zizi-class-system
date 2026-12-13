package cn.fish.cloud.classbuddy.core.summary.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总学生行业务对象。
 */
@Getter
@Setter
public class SummaryRowDTO {

    /** 成员 id */
    private Long memberId;

    /** 显示姓名 */
    private String displayName;

    /** 听：固定 2 —（周汇总不再统计听） */
    private Integer listenStatus;

    /** 读状态 */
    private Integer readStatus;

    /** 背状态 */
    private Integer reciteStatus;

    /** 纠正内容 */
    private List<SummaryCorrectionDTO> corrections = new ArrayList<>();

    /** 排序 */
    private Integer sortOrder;
}
