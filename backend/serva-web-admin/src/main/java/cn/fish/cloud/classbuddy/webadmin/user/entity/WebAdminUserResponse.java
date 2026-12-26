package cn.fish.cloud.classbuddy.webadmin.user.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 管理端用户列表响应。
 */
@Getter
@Setter
public class WebAdminUserResponse {

    /** 用户 id */
    private Long id;

    /** 手机号 */
    private String phone;

    /** 昵称 */
    private String nickname;

    /** 班级成员姓名（已加入班级，去重后顿号分隔） */
    private String memberNames;

    /** 是否管理员（只读） */
    private boolean admin;

    /** 是否老师 */
    private boolean teacher;

    /** 任教班级数 */
    private long teacherClassCount;

    /** 已加入班级数 */
    private long studentClassCount;

    /** 注册时间 */
    private LocalDateTime createdAt;
}
