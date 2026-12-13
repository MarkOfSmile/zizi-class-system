package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业课文快照：课文信息与按页分组的板块。
 */
@Getter
@Setter
public class AssignmentLessonDTO {

    /** 课文 id */
    private Long lessonId;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String lessonTitle;

    /** 课文页（按页序） */
    private List<AssignmentPageDTO> pages = new ArrayList<>();
}
