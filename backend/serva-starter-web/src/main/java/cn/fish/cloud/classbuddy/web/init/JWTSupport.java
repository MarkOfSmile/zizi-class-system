package cn.fish.cloud.classbuddy.web.init;

import cn.fish.cloud.classbuddy.common.jwt.JWTUtils;

/**
 * JWT 初始化组件：应用启动时按配置密钥初始化签名器与校验器。
 *
 * <p>JWT 签名器初始化耗时较长，提前到容器启动阶段，避免首次登录变慢。</p>
 */
public class JWTSupport {

    public JWTSupport(String jwtSecret) {
        JWTUtils.init(jwtSecret);
    }
}
