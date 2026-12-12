package cn.fish.cloud.classbuddy.core.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 示例登录配置。
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "serva.example.auth")
public class AuthProperties {

    /** 令牌有效期（秒），默认 7 天 */
    private int tokenExpirySeconds = 604800;

    /** 令牌类型，写入 JWT 的 type 字段 */
    private String tokenType = "app";

    /** APP 用户默认登录密码 */
    private String defaultPassword = "111111";
}
