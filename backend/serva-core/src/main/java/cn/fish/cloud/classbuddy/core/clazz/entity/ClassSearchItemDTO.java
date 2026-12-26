package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生搜索班级结果项。
 */
@Getter
@Setter
public class ClassSearchItemDTO {

    /** 班级 id */
    private Long id;

    /** 班级名称 */
    private String name;

    /** 创建老师显示名（昵称，缺省为手机号） */
    private String teacherName;

    /** 成员总数（含占位） */
    private long memberCount;

    /** 已加入人数 */
    private long joinedCount;

    /** 当前学生的加入状态：NONE/PENDING/JOINED/TEACHER */
    private String joinStatus;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
