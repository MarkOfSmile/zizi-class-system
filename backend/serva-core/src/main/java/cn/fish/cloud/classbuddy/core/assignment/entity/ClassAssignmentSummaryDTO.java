package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 教师视角的班级作业摘要：作业基本信息与本班完成统计。
 */
@Getter
@Setter
public class ClassAssignmentSummaryDTO {

    /** 作业 id */
    private Long id;

    /** 作业名称 */
    private String title;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 课文数（按来源课文去重） */
    private int lessonCount;

    /** 板块总数 */
    private int sectionCount;

    /** 选读板块数 */
    private int readSectionCount;

    /** 选背板块数 */
    private int reciteSectionCount;

    /** 本班已加入学生数 */
    private int studentCount;

    /** 读任务完成人数 */
    private int readCompletedCount;

    /** 背任务达标人数 */
    private int reciteCompletedCount;

    /** 其它作业已提交人数 */
    private int otherSubmittedCount;

    /** 其它作业已批改人数（通过或不通过） */
    private int otherGradedCount;

    /** 其它作业已通过人数 */
    private int otherPassedCount;

    /** 统计标签 */
    private List<String> tags = new ArrayList<>();
}
