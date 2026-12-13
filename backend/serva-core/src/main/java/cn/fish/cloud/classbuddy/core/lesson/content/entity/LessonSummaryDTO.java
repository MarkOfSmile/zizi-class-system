package cn.fish.cloud.classbuddy.core.lesson.content.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 教材课文摘要：用于作业发布时选择课文。
 */
@Getter
@Setter
public class LessonSummaryDTO {

    /** 课文 id */
    private Long lessonId;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String lessonTitle;

    /** 页数 */
    private int pageCount;

    /** 板块数 */
    private int sectionCount;
}
