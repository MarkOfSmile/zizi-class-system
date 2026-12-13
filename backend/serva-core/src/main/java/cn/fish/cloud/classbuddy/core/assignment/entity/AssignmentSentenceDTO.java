package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 作业板块句子快照：文本、角色与可选时间轴。
 */
@Getter
@Setter
public class AssignmentSentenceDTO {

    /** 句内序号（从 1 开始） */
    private int seq;

    /** 行号（多句同行时相同） */
    private int lineNo;

    /** 角色名（可空，仅展示，不参与评分） */
    private String roleName;

    /** 句子文本 */
    private String text;

    /** 起始时间（毫秒，可空） */
    private Integer startMs;

    /** 结束时间（毫秒，可空） */
    private Integer endMs;
}
