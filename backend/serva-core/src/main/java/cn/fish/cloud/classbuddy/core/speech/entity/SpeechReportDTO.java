package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 整段读/背评测的完整报告：总分、三维度、逐句、逐词与音素。
 */
@Getter
@Setter
public class SpeechReportDTO {

    /** 总分，0~100 */
    private int score;

    /** 发音准确度，0~100；无法判定为空 */
    private Integer accuracy;

    /** 流利度，0~100；无法判定为空 */
    private Integer fluency;

    /** 完整度，0~100；无法判定为空 */
    private Integer completion;

    /** 逐句结果；原始结果无 Sentences 时为空列表 */
    private List<SpeechSentenceReportDTO> sentences = new ArrayList<>();

    /** 顶层逐词结果；原始结果无顶层 Words 时为空列表 */
    private List<SpeechWordReportDTO> words = new ArrayList<>();
}
