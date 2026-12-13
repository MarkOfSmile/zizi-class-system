package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 完整评测报告中的逐句结果。
 */
@Getter
@Setter
public class SpeechSentenceReportDTO {

    /** 句序号（从 1 开始） */
    private int seq;

    /** 句子文本 */
    private String text;

    /** 句子总分，0~100 */
    private int score;

    /** 发音准确度，0~100；无法判定为空 */
    private Integer accuracy;

    /** 流利度，0~100；无法判定为空 */
    private Integer fluency;

    /** 完整度，0~100；无法判定为空 */
    private Integer completion;

    /** 逐词结果 */
    private List<SpeechWordReportDTO> words = new ArrayList<>();

    /** 句级音素结果 */
    private List<SpeechPhoneReportDTO> phones = new ArrayList<>();
}
