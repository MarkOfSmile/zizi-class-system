package cn.fish.cloud.classbuddy.core.speech.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 语音评测配置。
 *
 * <p>{@code provider} 默认 mock；配置为 tencent 时使用腾讯云 SOE。
 * 未配置密钥不影响应用启动，只在调用评测时返回失败。</p>
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "serva.speech")
public class SpeechProperties {

    /** 评测提供方：mock（默认）/ tencent */
    private String provider = "mock";

    /** 腾讯 SOE 评分宽松系数，默认 1.0（1.0~4.0，越小越宽松） */
    private double scoreCoeff = 1.0;

    /** 腾讯云 SOE 配置 */
    private Tencent tencent = new Tencent();

    /**
     * 腾讯云 SOE 子配置。
     */
    @Getter
    @Setter
    public static class Tencent {

        /** 腾讯云 SecretId */
        private String secretId;

        /** 腾讯云 SecretKey */
        private String secretKey;

        /** 地域，默认 ap-guangzhou */
        private String region = "ap-guangzhou";
    }
}