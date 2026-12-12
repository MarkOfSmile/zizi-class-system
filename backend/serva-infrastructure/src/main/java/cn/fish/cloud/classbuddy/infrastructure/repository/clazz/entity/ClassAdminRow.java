package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 班级管理分页投影：班级字段 + 老师信息 + 成员统计。
 */
@Getter
@Setter
public class ClassAdminRow {

    /** 班级 id */
    private Long id;

    /** 班级名称 */
    private String name;

    /** 创建老师用户 id */
    private Long teacherId;

    /** 老师手机号 */
    private String teacherPhone;

    /** 老师昵称 */
    private String teacherNickname;

    /** 邀请码 */
    private String inviteCode;

    /** 成员总数（含占位，未删除） */
    private Long memberCount;

    /** 已加入人数（未删除） */
    private Long joinedCount;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
