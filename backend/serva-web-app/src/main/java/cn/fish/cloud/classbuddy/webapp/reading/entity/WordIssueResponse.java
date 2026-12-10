package cn.fish.cloud.classbuddy.webapp.reading.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 句子快照中的问题词响应。
 */
@Getter
@Setter
public class WordIssueResponse {

    /** 问题词 */
    private String word;

    /** 问题类型：MISREAD / MISSING / EXTRA */
    private String type;
}
