package cn.fish.cloud.classbuddy.webapp.homework.entity;

import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechErrorWordResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechWordStatusResponse;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 单句评测结果响应。
 */
@Getter
@Setter
public class SentenceResultResponse {

    /** 句序 */
    private Integer seq;

    /** 参考句 */
    private String text;

    /** 最近一次逐词状态 */
    private List<SpeechWordStatusResponse> words = new ArrayList<>();

    /** 最近一次问题词 */
    private List<SpeechErrorWordResponse> problemWords = new ArrayList<>();

    /** 最好一次逐词状态 */
    private List<SpeechWordStatusResponse> bestWords = new ArrayList<>();

    /** 最好一次问题词 */
    private List<SpeechErrorWordResponse> bestProblemWords = new ArrayList<>();

    /** 最好一次问题数 */
    private Integer bestProblemCount;

    /** 有效评测次数 */
    private Integer attempts;

    /** 最近一次评测时间 */
    private LocalDateTime lastAttemptAt;
}
