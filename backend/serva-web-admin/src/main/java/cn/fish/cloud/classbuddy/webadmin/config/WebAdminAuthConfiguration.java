package cn.fish.cloud.classbuddy.webadmin.config;

import cn.fish.cloud.classbuddy.web.auth.TokenAuthProperties;
import cn.fish.cloud.classbuddy.web.interceptor.TokenAuthInterceptor;
import cn.fish.cloud.classbuddy.webadmin.auth.WebAdminAuthProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 管理端鉴权装配。
 *
 * <p>复用 starter 的 {@link TokenAuthInterceptor}，以独立配置实例化第二个拦截器，只作用于
 * {@code /api/v1/web-admin/**}；APP 侧通过 {@code serva.auth.exclude-paths} 排除该路径，
 * 两个拦截器不会同时校验同一请求。</p>
 */
@Configuration
@EnableConfigurationProperties(WebAdminAuthProperties.class)
public class WebAdminAuthConfiguration implements WebMvcConfigurer {

    private static final String ADMIN_PATH = "/api/v1/web-admin/**";

    private static final String LOGIN_PATH = "/api/v1/web-admin/auth/login";

    private final TokenAuthInterceptor webAdminTokenAuthInterceptor;

    public WebAdminAuthConfiguration(TokenAuthProperties appAuthProperties,
                                     WebAdminAuthProperties webAdminProperties) {
        this.webAdminTokenAuthInterceptor = buildInterceptor(appAuthProperties, webAdminProperties);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(webAdminTokenAuthInterceptor)
                .addPathPatterns(ADMIN_PATH)
                .excludePathPatterns(LOGIN_PATH);
    }

    /**
     * 复制 APP 鉴权的请求头、前缀与密钥，只替换令牌类型与放行规则。
     */
    private static TokenAuthInterceptor buildInterceptor(TokenAuthProperties appAuthProperties,
                                                         WebAdminAuthProperties webAdminProperties) {
        TokenAuthProperties properties = new TokenAuthProperties();
        properties.setEnabled(true);
        properties.setHeader(appAuthProperties.getHeader());
        properties.setTokenPrefix(appAuthProperties.getTokenPrefix());
        properties.setJwtSecret(appAuthProperties.getJwtSecret());
        properties.setRequiredType(webAdminProperties.getTokenType());
        return new TokenAuthInterceptor(properties);
    }
}
