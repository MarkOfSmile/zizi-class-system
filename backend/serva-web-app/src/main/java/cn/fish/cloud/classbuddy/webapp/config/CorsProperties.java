package cn.fish.cloud.classbuddy.webapp.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * 开发期 Web 预览跨域配置。
 *
 * <p>默认不放开任何来源；本地 Web 预览通过环境变量
 * {@code SERVA_CORS_ALLOWED_ORIGINS=http://localhost:8081} 开启。</p>
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "serva.web.cors")
public class CorsProperties {

    /** 允许的来源列表，默认空 */
    private List<String> allowedOrigins = new ArrayList<>();
}
