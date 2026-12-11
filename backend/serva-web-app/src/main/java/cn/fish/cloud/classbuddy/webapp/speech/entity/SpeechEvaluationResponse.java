package cn.fish.cloud.classbuddy.webapp.speech.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 单句语音评测响应。
 */
@Getter
@Setter
public class SpeechEvaluationResponse {

    /** 总分，0~100 */
    private int score;

    /** 问题词列表 */
    private List<SpeechErrorWordResponse> errorWords;

    /** 参考句全部词的逐词状态 */
    private List<SpeechWordStatusResponse> words;
}
