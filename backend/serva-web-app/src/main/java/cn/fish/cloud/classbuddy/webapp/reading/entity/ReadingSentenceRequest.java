package cn.fish.cloud.classbuddy.webapp.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 朗读记录请求中的句子快照。
 */
@Getter
@Setter
public class ReadingSentenceRequest {

    /** 句序，从 1 开始 */
    private Integer seq;

    /** 句子文本 */
    private String text;

    /** 句子得分 0~100 */
    private Integer score;

    /** 问题词列表 */
    private List<WordIssueRequest> errorWords;
}
