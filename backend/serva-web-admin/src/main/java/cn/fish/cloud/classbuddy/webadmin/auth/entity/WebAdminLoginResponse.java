package cn.fish.cloud.classbuddy.webadmin.auth.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端登录响应。
 */
@Getter
@Setter
public class WebAdminLoginResponse {

    /** 访问令牌 */
    private String token;

    /** 令牌有效期（秒） */
    private int expiresIn;

    /** 登录账号 */
    private String username;
}
