package cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 按课文聚合的朗读记录行。
 *
 * <p>由单表窗口函数查询返回：每个课文取最近一条记录，并带出练习次数与最近练习时间。</p>
 */
@Getter
@Setter
public class ReadingRecordAggregateRow {

    /** 课文 id */
    private Long lessonId;

    /** 练习当时的课本名称 */
    private String textbookName;

    /** 练习当时的单元名称 */
    private String unitName;

    /** 练习当时的课文标题 */
    private String lessonTitle;

    /** 最近一次总分 */
    private Integer lastScore;

    /** 练习次数 */
    private Integer practiceCount;

    /** 最近练习时间 */
    private LocalDateTime lastPracticedAt;
}
