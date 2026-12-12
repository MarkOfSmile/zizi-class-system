package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端课文句子响应。
 */
@Getter
@Setter
public class WebAdminSentenceResponse {

    /** 句子 id */
    private Long id;

    /** 句序（从 1 开始） */
    private Integer seq;

    /** 句子文本 */
    private String text;

    /** 示范音频起始毫秒 */
    private Integer startMs;

    /** 示范音频结束毫秒 */
    private Integer endMs;
}
