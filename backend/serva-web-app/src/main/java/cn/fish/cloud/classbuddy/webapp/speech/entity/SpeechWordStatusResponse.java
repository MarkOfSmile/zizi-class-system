package cn.fish.cloud.classbuddy.webapp.speech.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 逐词状态响应。
 */
@Getter
@Setter
public class SpeechWordStatusResponse {

    /** 原文词 */
    private String word;

    /** 状态：CORRECT/MISREAD/MISSING */
    private String status;
}
