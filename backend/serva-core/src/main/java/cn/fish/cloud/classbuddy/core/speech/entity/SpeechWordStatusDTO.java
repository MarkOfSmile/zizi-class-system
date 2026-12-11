package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 参考句中的一个词及其对错状态。
 */
@Getter
@Setter
public class SpeechWordStatusDTO {

    /** 原文词（保留原标点） */
    private String word;

    /** 状态：CORRECT 读对，MISREAD 读错，MISSING 漏读 */
    private String status;

    public SpeechWordStatusDTO() {
    }

    /**
     * 构造逐词状态。
     *
     * @param word   原文词
     * @param status 状态
     */
    public SpeechWordStatusDTO(String word, String status) {
        this.word = word;
        this.status = status;
    }
}
