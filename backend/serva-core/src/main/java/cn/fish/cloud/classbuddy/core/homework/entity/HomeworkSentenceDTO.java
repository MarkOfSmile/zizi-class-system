package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 作业快照句子业务对象。
 */
@Getter
@Setter
public class HomeworkSentenceDTO {

    /** 句序，从 1 开始 */
    private Integer seq;

    /** 句子文本 */
    private String text;

    /** 示范音频起始毫秒 */
    private Integer startMs;

    /** 示范音频结束毫秒 */
    private Integer endMs;
}
