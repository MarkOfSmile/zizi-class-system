package cn.fish.cloud.classbuddy.webapp.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 新建朗读记录请求。
 */
@Getter
@Setter
public class ReadingRecordSaveRequest {

    /** 课文 id */
    private Long lessonId;

    /** 练习当时的课本名称 */
    private String textbookName;

    /** 练习当时的单元名称 */
    private String unitName;

    /** 练习当时的课文标题 */
    private String lessonTitle;

    /** 课文总句数 */
    private Integer totalCount;

    /** 本次已练句子快照 */
    private List<ReadingSentenceRequest> sentences;
}
