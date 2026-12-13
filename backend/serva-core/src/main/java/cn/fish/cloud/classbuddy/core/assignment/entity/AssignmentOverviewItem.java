package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生首页一条作业（按作业与班级组合展示）。
 */
@Getter
@Setter
public class AssignmentOverviewItem {

    /** 作业 id */
    private Long assignmentId;

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 作业名称 */
    private String title;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String lessonTitle;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 读分数线，0~100 */
    private int readScoreLine;

    /** 背分数线，0~100 */
    private int reciteScoreLine;

    /** 选读板块总数 */
    private int readSectionTotal;

    /** 已完成的选读板块数 */
    private int readSectionDone;

    /** 选背板块总数 */
    private int reciteSectionTotal;

    /** 已达标的选背板块数 */
    private int reciteSectionDone;

    /** 其它作业状态：0 未提交，1 待批改，2 通过，3 不通过 */
    private int otherStatus;

    /** 任务列表：每个选读/选背板块各一条，再加一条其它作业 */
    private List<AssignmentOverviewTask> tasks = new ArrayList<>();
}
