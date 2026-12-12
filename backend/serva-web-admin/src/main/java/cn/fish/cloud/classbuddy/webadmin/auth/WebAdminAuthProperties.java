package cn.fish.cloud.classbuddy.webadmin.auth;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Web 管理端固定账号配置。
 *
 * <p>管理端只有一个配置账号，不写入 {@code cs_user}，也不参与用户管理列表；
 * 账号密码通过环境变量覆盖，生产环境必须替换默认值。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "serva.web-admin")
public class WebAdminAuthProperties {

    /** 固定登录账号 */
    private String username = "admin";

    /** 固定登录密码 */
    private String password;

    /** 令牌有效期（秒），默认 12 小时 */
    private int tokenExpirySeconds = 43200;

    /** 令牌类型，固定 web-admin，与 APP 令牌隔离 */
    private String tokenType = "web-admin";
}
