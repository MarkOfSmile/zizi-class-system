package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 管理端课文响应：课文详情 + 句子列表。
 */
@Getter
@Setter
public class WebAdminLessonResponse {

    /** 课文 id */
    private Long id;

    /** 所属课本 id */
    private Long textbookId;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String title;

    /** 句子数量 */
    private Integer sentenceCount;

    /** 示范音频是否就绪 */
    private boolean audioReady;

    /** 示范音频时长（毫秒） */
    private Integer audioDurationMs;

    /** 句子列表 */
    private List<WebAdminSentenceResponse> sentences;
}
