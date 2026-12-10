package cn.fish.cloud.classbuddy.webapp.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 课文摘要响应。
 */
@Getter
@Setter
public class LessonSummaryResponse {

    /** 课文 id */
    private Long id;

    /** 单元名称 */
    private String unitName;

    /** 单元排序 */
    private Integer unitSort;

    /** 课文标题 */
    private String title;

    /** 句子数量 */
    private Integer sentenceCount;

    /** 示范音频是否就绪 */
    private boolean audioReady;
}
