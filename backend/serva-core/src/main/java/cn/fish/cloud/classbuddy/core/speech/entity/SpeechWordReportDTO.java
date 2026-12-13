package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 完整评测报告中的逐词结果。
 */
@Getter
@Setter
public class SpeechWordReportDTO {

    /** 识别到的单词 */
    private String word;

    /** 参考单词（已去掉序号后缀） */
    private String referenceWord;

    /** 单词准确度，0~100；无法判定为空 */
    private Integer accuracy;

    /** 单词流利度，0~100；无法判定为空 */
    private Integer fluency;

    /** 腾讯 MatchTag 原始值 */
    private String matchTag;

    /** 问题类型：NONE/MISREAD/MISSING/EXTRA/UNKNOWN */
    private String issue;

    /** 逐词音素结果 */
    private List<SpeechPhoneReportDTO> phones = new ArrayList<>();
}
