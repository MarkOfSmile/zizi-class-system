package cn.fish.cloud.classbuddy.core.lesson.content.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 教材课文摘要：用于作业发布时选择课本、单元与页面。
 */
@Getter
@Setter
public class LessonSummaryDTO {

    /** 课文 id */
    private Long lessonId;

    /** 课本 id；夹具实现可空 */
    private Long textbookId;

    /** 课本名称 */
    private String textbookName;

    /** 年级：1~6；夹具实现可空 */
    private Integer grade;

    /** 册次：1 上册，2 下册；夹具实现可空 */
    private Integer semester;

    /** 单元名称 */
    private String unitName;

    /** 单元排序；夹具实现可空 */
    private Integer unitSort;

    /** 课文标题 */
    private String lessonTitle;

    /** 页数 */
    private int pageCount;

    /** 板块数 */
    private int sectionCount;
}
