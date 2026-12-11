package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 作业快照句子响应。
 */
@Getter
@Setter
public class HomeworkSentenceResponse {

    /** 句序 */
    private Integer seq;

    /** 句子文本 */
    private String text;

    /** 起始毫秒 */
    private Integer startMs;

    /** 结束毫秒 */
    private Integer endMs;
}
