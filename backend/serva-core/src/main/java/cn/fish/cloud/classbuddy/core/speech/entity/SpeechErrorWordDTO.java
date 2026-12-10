package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 评测错词业务对象。
 *
 * <p>只承载读错、漏读、多读三类问题词，{@code type} 取 {@link IssueType} 的名称。</p>
 */
@Getter
@Setter
public class SpeechErrorWordDTO {

    /** 问题词 */
    private String word;

    /** 问题类型：MISREAD / MISSING / EXTRA */
    private String type;

    public SpeechErrorWordDTO() {
    }

    /**
     * 构造错词业务对象。
     *
     * @param word 问题词
     * @param type 问题类型
     */
    public SpeechErrorWordDTO(String word, String type) {
        this.word = word;
        this.type = type;
    }
}
