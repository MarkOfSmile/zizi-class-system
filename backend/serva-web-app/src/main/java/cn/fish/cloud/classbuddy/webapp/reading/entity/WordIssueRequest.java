package cn.fish.cloud.classbuddy.webapp.reading.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 朗读记录请求中的问题词。
 */
@Getter
@Setter
public class WordIssueRequest {

    /** 问题词 */
    private String word;

    /** 问题类型：MISREAD / MISSING / EXTRA */
    private String type;
}
