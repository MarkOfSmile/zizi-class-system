package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 单句语音评测结果业务对象。
 */
@Getter
@Setter
public class SpeechEvaluationDTO {

    /** 总分，0~100 */
    private int score;

    /** 问题词列表；无问题时为空列表 */
    private List<SpeechErrorWordDTO> errorWords = new ArrayList<>();

    /** 参考句全部词的逐词状态；个人跟读页面不展示，可为空列表 */
    private List<SpeechWordStatusDTO> words = new ArrayList<>();

    /** 多读处数；多读词只计数，不进入问题词与逐词状态 */
    private int extraCount;

    public SpeechEvaluationDTO() {
    }

    /**
     * 构造评测结果。
     *
     * @param score      总分
     * @param errorWords 问题词列表
     */
    public SpeechEvaluationDTO(int score, List<SpeechErrorWordDTO> errorWords) {
        this.score = score;
        this.errorWords = errorWords == null ? new ArrayList<>() : new ArrayList<>(errorWords);
    }
}
