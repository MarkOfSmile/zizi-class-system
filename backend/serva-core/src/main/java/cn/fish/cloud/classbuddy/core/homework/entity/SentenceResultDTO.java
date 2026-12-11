package cn.fish.cloud.classbuddy.core.homework.entity;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordStatusDTO;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 单句评测结果业务对象。
 */
@Getter
@Setter
public class SentenceResultDTO {

    /** 句序 */
    private Integer seq;

    /** 参考句文本 */
    private String text;

    /** 最近一次逐词状态 */
    private List<SpeechWordStatusDTO> words = new ArrayList<>();

    /** 最近一次问题词 */
    private List<SpeechErrorWordDTO> problemWords = new ArrayList<>();

    /** 最好一次逐词状态 */
    private List<SpeechWordStatusDTO> bestWords = new ArrayList<>();

    /** 最好一次问题词 */
    private List<SpeechErrorWordDTO> bestProblemWords = new ArrayList<>();

    /** 最好一次问题数 */
    private Integer bestProblemCount;

    /** 有效评测次数 */
    private Integer attempts;

    /** 最近一次评测时间 */
    private LocalDateTime lastAttemptAt;
}
