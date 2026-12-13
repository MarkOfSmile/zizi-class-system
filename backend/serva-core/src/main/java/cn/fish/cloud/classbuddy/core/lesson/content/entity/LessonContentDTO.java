package cn.fish.cloud.classbuddy.core.lesson.content.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 教材课文完整内容：页、板块、句子与音频元数据。
 */
@Getter
@Setter
public class LessonContentDTO {

    /** 课文 id */
    private Long lessonId;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String lessonTitle;

    /** 课文页列表（按页序） */
    private List<LessonPageDTO> pages;
}
