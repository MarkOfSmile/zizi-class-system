package cn.fish.cloud.classbuddy.core.operations.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 管理端班级成员业务对象。
 */
@Getter
@Setter
public class ManagedClassMemberDTO {

    /** 成员 id */
    private Long id;

    /** 学生用户 id；待加入占位为空 */
    private Long userId;

    /** 显示姓名 */
    private String displayName;

    /** 是否已加入 */
    private boolean joined;

    /** 加入时间 */
    private LocalDateTime joinedAt;

    /** 学生手机号；占位或用户已删除为空 */
    private String phone;

    /** 学生昵称；占位或用户已删除为空 */
    private String nickname;
}
