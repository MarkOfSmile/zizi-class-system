package cn.fish.cloud.classbuddy.webadmin.textbook.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 课本详情中的课文摘要响应。
 */
@Getter
@Setter
public class WebAdminLessonSummaryResponse {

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
