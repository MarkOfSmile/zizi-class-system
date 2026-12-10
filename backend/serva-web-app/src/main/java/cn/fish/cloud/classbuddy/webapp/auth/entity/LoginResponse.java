package cn.fish.cloud.classbuddy.webapp.auth.entity;

import cn.fish.cloud.classbuddy.webapp.user.entity.UserResponse;
import lombok.Getter;
import lombok.Setter;

/**
 * 登录响应。
 */
@Getter
@Setter
public class LoginResponse {

    /** 访问令牌 */
    private String token;

    /** 令牌有效期（秒） */
    private int expiresIn;

    /** 登录用户 */
    private UserResponse user;
}
