package cn.fish.cloud.classbuddy.infrastructure.repository.user.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 用户管理分页投影：用户字段 + 班级成员姓名 + 任教/已加入班级数。
 */
@Getter
@Setter
public class UserAdminRow {

    /** 用户 id */
    private Long id;

    /** 手机号 */
    private String phone;

    /** 昵称 */
    private String nickname;

    /** 班级成员姓名（已加入班级，去重后顿号分隔） */
    private String memberNames;

    /** 是否管理员：0 否，1 是 */
    private Integer isAdmin;

    /** 是否老师：0 否，1 是 */
    private Integer isTeacher;

    /** 任教班级数（未删除） */
    private Long teacherClassCount;

    /** 已加入班级数（joined=1 且未删除） */
    private Long studentClassCount;

    /** 注册时间 */
    private LocalDateTime createdAt;
}
