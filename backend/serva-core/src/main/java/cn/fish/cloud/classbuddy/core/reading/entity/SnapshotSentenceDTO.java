package cn.fish.cloud.classbuddy.core.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 句子快照：记录一次练习中某一句的文本、得分与问题词。
 */
@Getter
@Setter
public class SnapshotSentenceDTO {

    /** 句序，从 1 开始 */
    private Integer seq;

    /** 句子文本 */
    private String text;

    /** 句子得分 0~100 */
    private Integer score;

    /** 问题词列表 */
    private List<WordIssueDTO> errorWords;
}
