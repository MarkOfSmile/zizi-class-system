package cn.fish.cloud.classbuddy.webapp.auth.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 手机号登录请求。
 */
@Getter
@Setter
public class PhoneLoginRequest {

    /** 手机号 */
    private String phone;

    /** 密码 */
    private String password;
}
