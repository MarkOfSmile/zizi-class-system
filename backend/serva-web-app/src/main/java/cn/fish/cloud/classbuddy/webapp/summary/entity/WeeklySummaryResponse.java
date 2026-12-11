package cn.fish.cloud.classbuddy.webapp.summary.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总响应。
 */
@Getter
@Setter
public class WeeklySummaryResponse {

    /** 汇总 id */
    private Long id;

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 周一日期 */
    private LocalDate weekStart;

    /** 周日日期 */
    private LocalDate weekEnd;

    /** 状态：0 更新中，1 已定稿 */
    private Integer status;

    /** 本周课文名称 */
    private List<String> lessonNames = new ArrayList<>();

    /** 生成时间 */
    private LocalDateTime generatedAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 定稿时间 */
    private LocalDateTime finalizedAt;

    /** 学生行 */
    private List<SummaryRowResponse> rows = new ArrayList<>();
}
