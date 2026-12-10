package cn.fish.cloud.classbuddy.webapp.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 课文句子响应。
 */
@Getter
@Setter
public class SentenceResponse {

    /** 句子 id */
    private Long id;

    /** 句序（从 1 开始） */
    private Integer seq;

    /** 句子文本 */
    private String text;

    /** 示范音频起始毫秒，未定位为空 */
    private Integer startMs;

    /** 示范音频结束毫秒，未定位为空 */
    private Integer endMs;
}
