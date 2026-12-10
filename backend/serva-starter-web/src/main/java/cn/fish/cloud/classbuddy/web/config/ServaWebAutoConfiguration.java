package cn.fish.cloud.classbuddy.web.config;

import cn.fish.cloud.classbuddy.web.advice.TraceResponseAdvice;
import cn.fish.cloud.classbuddy.web.aop.ControllerMethodLogAop;
import cn.fish.cloud.classbuddy.web.auth.TokenAuthProperties;
import cn.fish.cloud.classbuddy.web.context.SpringContext;
import cn.fish.cloud.classbuddy.web.exception.GlobalExceptionHandler;
import cn.fish.cloud.classbuddy.web.init.JWTSupport;
import cn.fish.cloud.classbuddy.web.interceptor.TokenAuthInterceptor;
import cn.fish.cloud.classbuddy.web.interceptor.TraceInterceptor;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.boot.autoconfigure.web.servlet.MultipartProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * serva-starter-web 自动装配。
 *
 * <p>装配链路追踪、统一异常、控制器日志、令牌鉴权与 Spring 上下文工具；
 * 调用方只需引入依赖并配置 {@code serva.auth.*}。</p>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(TokenAuthProperties.class)
public class ServaWebAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SpringContext servaSpringContext() {
        return new SpringContext();
    }

    @Bean
    @ConditionalOnMissingBean
    public JWTSupport servaJwtSupport(TokenAuthProperties properties) {
        return new JWTSupport(properties.getJwtSecret());
    }

    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler servaGlobalExceptionHandler(MultipartProperties multipartProperties) {
        return new GlobalExceptionHandler(multipartProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public ControllerMethodLogAop servaControllerMethodLogAop() {
        return new ControllerMethodLogAop();
    }

    @Bean
    @ConditionalOnMissingBean
    public TraceResponseAdvice servaTraceResponseAdvice() {
        return new TraceResponseAdvice();
    }

    @Bean
    @ConditionalOnMissingBean
    public TraceInterceptor servaTraceInterceptor() {
        return new TraceInterceptor();
    }

    @Bean
    @ConditionalOnMissingBean
    public TokenAuthInterceptor servaTokenAuthInterceptor(TokenAuthProperties properties) {
        return new TokenAuthInterceptor(properties);
    }

    /**
     * 雪花 id 超出 JavaScript 安全整数范围，统一序列化为字符串。
     * 允许多个 customizer 共存，因此不设 missing-bean 条件。
     */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer servaLongToStringCustomizer() {
        return builder -> builder.serializerByType(Long.class, ToStringSerializer.instance)
                .serializerByType(Long.TYPE, ToStringSerializer.instance);
    }

    @Bean
    public WebMvcConfigurer servaWebMvcConfigurer(TraceInterceptor traceInterceptor,
                                                  TokenAuthInterceptor tokenAuthInterceptor,
                                                  TokenAuthProperties properties) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(traceInterceptor).addPathPatterns("/**");
                if (properties.isEnabled()) {
                    registry.addInterceptor(tokenAuthInterceptor)
                            .addPathPatterns("/**")
                            .excludePathPatterns(properties.getExcludePaths());
                }
            }
        };
    }
}
