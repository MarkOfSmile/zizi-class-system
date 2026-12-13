package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 教师查看单个学生在某次作业下的读/背报告与其它作业详情。
 */
@Getter
@Setter
public class TeacherAssignmentStudentDTO {

    /** 作业 id */
    private Long assignmentId;

    /** 作业名称 */
    private String title;

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 学生用户 id */
    private Long userId;

    /** 班级成员 id */
    private Long memberId;

    /** 班内显示姓名 */
    private String displayName;

    /** 板块进度与录音，按作业内顺序 */
    private List<TeacherAssignmentSectionDTO> sections = new ArrayList<>();

    /** 其它作业详情 */
    private AssignmentOtherDTO other;
}
