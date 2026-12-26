package cn.fish.cloud.classbuddy.core.operations.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 管理端用户业务对象。
 */
@Getter
@Setter
public class ManagedUserDTO {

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

    /** 是否老师（可设置/取消） */
    private boolean teacher;

    /** 任教班级数 */
    private long teacherClassCount;

    /** 已加入班级数 */
    private long studentClassCount;

    /** 注册时间 */
    private LocalDateTime createdAt;
}
