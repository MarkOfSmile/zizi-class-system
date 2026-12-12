package cn.fish.cloud.classbuddy.webadmin.auth.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端登录请求。
 */
@Getter
@Setter
public class WebAdminLoginRequest {

    /** 固定账号 */
    private String username;

    /** 密码 */
    private String password;
}
