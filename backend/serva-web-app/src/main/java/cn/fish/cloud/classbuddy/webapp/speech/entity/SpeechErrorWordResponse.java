package cn.fish.cloud.classbuddy.webapp.speech.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 评测问题词响应。
 */
@Getter
@Setter
public class SpeechErrorWordResponse {

    /** 问题词 */
    private String word;

    /** 问题类型：MISREAD / MISSING / EXTRA */
    private String type;
}
