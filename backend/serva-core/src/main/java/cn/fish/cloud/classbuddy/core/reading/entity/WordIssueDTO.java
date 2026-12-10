package cn.fish.cloud.classbuddy.core.reading.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 句子快照中的问题词。
 */
@Getter
@Setter
public class WordIssueDTO {

    /** 问题词 */
    private String word;

    /** 问题类型：MISREAD / MISSING / EXTRA */
    private String type;
}
