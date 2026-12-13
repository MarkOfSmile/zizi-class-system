package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生首页课本预览：取最新作业的第一个板块及其所属课文的页范围。
 */
@Getter
@Setter
public class AssignmentTextbookPreview {

    /** 作业 id */
    private Long assignmentId;

    /** 课文 id */
    private Long lessonId;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String lessonTitle;

    /** 课文在作业中的页码（升序） */
    private List<Integer> pageNos = new ArrayList<>();

    /** 页数 */
    private int pageCount;

    /** 首个板块快照 id */
    private Long sectionId;

    /** 首个板块标题 */
    private String sectionTitle;

    /** 首个板块页图签名直链 */
    private String pageImageUrl;
}
