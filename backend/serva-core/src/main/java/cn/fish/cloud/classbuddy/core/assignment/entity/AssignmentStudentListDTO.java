package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 单次作业的班级学生状态列表：作业指标与逐人进度。
 */
@Getter
@Setter
public class AssignmentStudentListDTO {

    /** 作业 id */
    private Long assignmentId;

    /** 作业名称 */
    private String title;

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 读分数线 */
    private int readScoreLine;

    /** 读有效次数要求 */
    private int readValidCount;

    /** 背分数线 */
    private int reciteScoreLine;

    /** 统计标签 */
    private List<String> tags = new ArrayList<>();

    /** 本班学生状态，按姓名排序 */
    private List<AssignmentStudentDTO> students = new ArrayList<>();
}
