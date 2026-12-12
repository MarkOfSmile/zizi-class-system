package cn.fish.cloud.classbuddy.core.speech.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 语音评测配置。
 *
 * <p>{@code provider} 默认 mock；配置为 tencent 时由服务器签发腾讯云 STS 临时凭证。
 * 未配置密钥不影响应用启动，只在申请凭证时返回失败。</p>
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "serva.speech")
public class SpeechProperties {

    /** 评测提供方：mock（默认）/ tencent */
    private String provider = "mock";

    /** 评分苛刻系数，随凭证下发给手机，默认 1.0（1.0~4.0，越小越宽松） */
    private double scoreCoeff = 1.0;

    /** STS 临时凭证有效期（秒），默认 1800 */
    private int credentialTtlSeconds = 1800;

    /** 同一用户每分钟最多申请凭证的次数，默认 20 */
    private int credentialRateLimitPerMinute = 20;

    /** 读错的单词准确度阈值，默认 60 */
    private int wordPassScore = 60;

    /** 腾讯云配置 */
    private Tencent tencent = new Tencent();

    /**
     * 腾讯云子配置。
     */
    @Getter
    @Setter
    public static class Tencent {

        /** 腾讯云口语评测 AppId */
        private String appId;

        /** 腾讯云 SecretId */
        private String secretId;

        /** 腾讯云 SecretKey */
        private String secretKey;

        /** 地域，默认 ap-guangzhou */
        private String region = "ap-guangzhou";
    }
}
