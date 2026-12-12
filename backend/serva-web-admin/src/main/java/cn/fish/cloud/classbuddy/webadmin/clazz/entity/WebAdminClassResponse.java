package cn.fish.cloud.classbuddy.webadmin.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 管理端班级列表响应。
 */
@Getter
@Setter
public class WebAdminClassResponse {

    /** 班级 id */
    private Long id;

    /** 班级名称 */
    private String name;

    /** 所属老师用户 id */
    private Long teacherId;

    /** 老师手机号 */
    private String teacherPhone;

    /** 老师昵称 */
    private String teacherNickname;

    /** 邀请码 */
    private String inviteCode;

    /** 成员总数（含占位） */
    private long memberCount;

    /** 已加入人数 */
    private long joinedCount;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
