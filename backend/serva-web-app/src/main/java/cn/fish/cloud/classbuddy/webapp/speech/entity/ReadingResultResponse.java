package cn.fish.cloud.classbuddy.webapp.speech.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 个人跟读一次评测的解析结果响应。
 */
@Getter
@Setter
public class ReadingResultResponse {

    /** 总分，0~100 */
    private int score;

    /** 问题词；只含读错与漏读 */
    private List<SpeechErrorWordResponse> errorWords;

    /** 多读处数 */
    private int extraCount;
}
