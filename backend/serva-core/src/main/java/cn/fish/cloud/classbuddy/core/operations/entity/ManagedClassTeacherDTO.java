package cn.fish.cloud.classbuddy.core.operations.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端班级教师业务对象。
 */
@Getter
@Setter
public class ManagedClassTeacherDTO {

    /** 教师用户 id */
    private Long userId;

    /** 手机号 */
    private String phone;

    /** 昵称 */
    private String nickname;

    /** 是否班级创建者 */
    private boolean owner;
}
