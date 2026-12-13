package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 发布/修改作业时选中的教材板块与读背开关。
 */
@Getter
@Setter
public class AssignmentSectionSelection {

    /** 课文 id */
    private Long lessonId;

    /** 课文页 id */
    private Long pageId;

    /** 板块 id */
    private Long sectionId;

    /** 是否选读 */
    private boolean read;

    /** 是否选背 */
    private boolean recite;
}
