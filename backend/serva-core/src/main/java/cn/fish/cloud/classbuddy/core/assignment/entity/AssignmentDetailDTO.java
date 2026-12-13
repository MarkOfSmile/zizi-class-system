package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生作业详情：板块快照、读/背指标、其它作业与本人完成状态。
 */
@Getter
@Setter
public class AssignmentDetailDTO {

    /** 作业 id */
    private Long id;

    /** 作业名称 */
    private String title;

    /** 目标班级 id */
    private List<Long> classIds = new ArrayList<>();

    /** 目标班级名称 */
    private List<String> classNames = new ArrayList<>();

    /** 读分数线，0~100 */
    private int readScoreLine;

    /** 读有效次数 */
    private int readValidCount;

    /** 背分数线，0~100 */
    private int reciteScoreLine;

    /** 其它作业说明 */
    private String otherDescription;

    /** 其它作业统计标签 */
    private List<String> otherTags = new ArrayList<>();

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 板块快照（按作业内顺序） */
    private List<AssignmentSectionDTO> sections = new ArrayList<>();

    /** 板块按课文/页分组 */
    private List<AssignmentLessonDTO> lessons = new ArrayList<>();

    /** 其它作业状态：0 未提交，1 待批改，2 通过，3 不通过 */
    private int otherStatus;

    /** 其它作业人工分 */
    private Integer manualScore;

    /** 本人读是否完成 */
    private boolean readCompleted;

    /** 本人背是否完成 */
    private boolean reciteCompleted;
}
