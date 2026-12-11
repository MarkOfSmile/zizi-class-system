package cn.fish.cloud.classbuddy.webapp.summary.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 测试专用周汇总触发请求。
 */
@Getter
@Setter
public class WeeklySummaryRunRequest {

    /** 周一日期；为空取上一自然周 */
    private LocalDate weekStart;

    /** 是否定稿 */
    private Boolean finalize;

    /** 班级 id；为空处理全部班级 */
    private Long classId;
}
