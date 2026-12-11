package cn.fish.cloud.classbuddy.webapp.summary.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 周汇总纠正项响应。
 */
@Getter
@Setter
public class SummaryCorrectionResponse {

    /** 类型：FLAG / WORD */
    private String kind;

    /** 标记 */
    private String flag;

    /** 问题词 */
    private String word;

    /** 问题类型 */
    private String type;
}
