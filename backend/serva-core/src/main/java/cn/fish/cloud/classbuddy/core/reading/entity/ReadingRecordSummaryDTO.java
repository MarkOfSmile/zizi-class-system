package cn.fish.cloud.classbuddy.core.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 朗读记录摘要业务对象。
 */
@Getter
@Setter
public class ReadingRecordSummaryDTO {

    /** 记录 id */
    private Long id;

    /** 整篇总分 0~100 */
    private Integer totalScore;

    /** 已练句数 */
    private Integer practicedCount;

    /** 课文总句数 */
    private Integer totalCount;

    /** 是否完成全部句子 */
    private boolean completed;

    /** 练习时间 */
    private LocalDateTime practicedAt;
}
