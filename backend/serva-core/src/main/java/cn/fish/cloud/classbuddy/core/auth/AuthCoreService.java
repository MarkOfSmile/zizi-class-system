package cn.fish.cloud.classbuddy.core.auth;

import cn.fish.cloud.classbuddy.core.auth.entity.LoginDTO;

/**
 * 认证核心服务。
 */
public interface AuthCoreService {

    /**
     * 手机号免密登录：不存在则自动注册。
     *
     * @param phone 手机号
     * @return 登录结果
     */
    LoginDTO phoneLogin(String phone);
}
