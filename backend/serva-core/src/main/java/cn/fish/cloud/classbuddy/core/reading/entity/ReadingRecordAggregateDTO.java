package cn.fish.cloud.classbuddy.core.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 按课文聚合的朗读记录业务对象。
 */
@Getter
@Setter
public class ReadingRecordAggregateDTO {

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
