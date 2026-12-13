package cn.fish.cloud.classbuddy.webapp.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 作业板块选择请求：课文页/块与读背开关。
 */
@Getter
@Setter
public class AssignmentSectionRequest {

    /** 课文 id */
    private Long lessonId;

    /** 课文页 id */
    private Long pageId;

    /** 板块 id */
    private Long sectionId;

    /** 是否选读 */
    private Boolean read;

    /** 是否选背 */
    private Boolean recite;
}
