package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 老师在班级内查看学生作业提交详情。
 */
@Getter
@Setter
public class ClassStudentDetailDTO {

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 学生成员 id */
    private Long memberId;

    /** 学生显示姓名 */
    private String displayName;

    /** 是否已加入 */
    private boolean joined;

    /** 加入时间 */
    private LocalDateTime joinedAt;

    /** 该学生可见的班级作业，按发布时间倒序 */
    private List<ClassStudentHomeworkDTO> homeworks = new ArrayList<>();
}
