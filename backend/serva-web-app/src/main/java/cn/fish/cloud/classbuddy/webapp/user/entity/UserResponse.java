package cn.fish.cloud.classbuddy.webapp.user.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 用户响应。
 */
@Getter
@Setter
public class UserResponse {

    /** 用户 id */
    private Long id;

    /** 手机号 */
    private String phone;

    /** 昵称 */
    private String nickname;

    /** 是否管理员 */
    private boolean admin;

    /** 是否老师 */
    private boolean teacher;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
