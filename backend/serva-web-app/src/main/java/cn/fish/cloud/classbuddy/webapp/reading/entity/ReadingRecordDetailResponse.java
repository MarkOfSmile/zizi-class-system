package cn.fish.cloud.classbuddy.webapp.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 朗读记录详情响应：摘要字段 + 练习当时的课文信息与句子快照。
 */
@Getter
@Setter
public class ReadingRecordDetailResponse extends ReadingRecordSummaryResponse {

    /** 练习当时的课本名称 */
    private String textbookName;

    /** 练习当时的单元名称 */
    private String unitName;

    /** 练习当时的课文标题 */
    private String lessonTitle;

    /** 句子快照 */
    private List<ReadingSentenceResponse> sentences;
}
