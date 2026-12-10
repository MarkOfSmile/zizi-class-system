package cn.fish.cloud.classbuddy.web.auth;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 登录鉴权配置。
 *
 * <p>默认关闭，示例工程在 application.yml 中显式开启；开启后除放行路径外均要求携带有效令牌。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "serva.auth")
public class TokenAuthProperties {

    /** 是否开启登录鉴权 */
    private boolean enabled = false;

    /** 令牌请求头名称 */
    private String header = "Authorization";

    /** 令牌前缀，默认 Bearer */
    private String tokenPrefix = "Bearer ";

    /** JWT 签名密钥；为空时使用内置开发密钥，生产必须通过环境变量覆盖 */
    private String jwtSecret;

    /** 放行路径（Ant 风格） */
    private List<String> excludePaths = new ArrayList<>();

    /** 要求的令牌类型；为空时不校验类型 */
    private String requiredType;
}
