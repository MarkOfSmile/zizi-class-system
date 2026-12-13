package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 老师作业编辑详情：班级、指标、其它说明/标签、截止时间、板块快照与按课文分组。
 */
@Getter
@Setter
public class AssignmentEditDTO {

    /** 作业 id */
    private Long id;

    /** 作业名称 */
    private String title;

    /** 目标班级 id */
    private List<Long> classIds = new ArrayList<>();

    /** 目标班级名称 */
    private List<String> classNames = new ArrayList<>();

    /** 读分数线（0~100） */
    private Integer readScoreLine;

    /** 读有效次数（1~10） */
    private Integer readValidCount;

    /** 背分数线（0~100） */
    private Integer reciteScoreLine;

    /** 其它作业说明（0~500 字） */
    private String otherDescription;

    /** 其它作业统计标签 */
    private List<String> otherTags = new ArrayList<>();

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 板块快照（按作业内顺序平铺） */
    private List<AssignmentSectionDTO> sections = new ArrayList<>();

    /** 板块快照按课文/页分组 */
    private List<AssignmentLessonDTO> lessons = new ArrayList<>();
}
