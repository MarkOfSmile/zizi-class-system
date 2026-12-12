package cn.fish.cloud.classbuddy.webadmin.auth.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 当前管理端登录信息。
 */
@Getter
@AllArgsConstructor
public class WebAdminMeResponse {

    /** 登录账号 */
    private final String username;
}
