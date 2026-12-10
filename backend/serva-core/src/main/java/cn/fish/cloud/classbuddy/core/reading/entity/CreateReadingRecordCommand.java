package cn.fish.cloud.classbuddy.core.reading.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 新建朗读记录命令：由 APP 提交本次已练句子快照。
 */
@Getter
@Setter
public class CreateReadingRecordCommand {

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

    /** 已练句子快照 */
    private List<SnapshotSentenceDTO> sentences;
}
