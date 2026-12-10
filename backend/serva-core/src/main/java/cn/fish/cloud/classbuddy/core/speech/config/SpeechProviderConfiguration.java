package cn.fish.cloud.classbuddy.core.speech.config;

import cn.fish.cloud.classbuddy.core.speech.SpeechEvalProvider;
import cn.fish.cloud.classbuddy.core.speech.impl.MockSpeechEvalProvider;
import cn.fish.cloud.classbuddy.core.speech.impl.TencentSpeechEvalProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 语音评测提供方装配。
 *
 * <p>按 {@code serva.speech.provider} 返回 Mock 或腾讯实现，默认 mock。
 * 腾讯密钥缺失只记录警告、不阻断启动，便于本地与 CI 无密钥运行。</p>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class SpeechProviderConfiguration {

    private final SpeechProperties speechProperties;

    /**
     * 评测提供方。
     *
     * @return mock 或腾讯 SOE 实现
     */
    @Bean
    public SpeechEvalProvider speechEvalProvider() {
        String provider = speechProperties.getProvider();
        if ("tencent".equalsIgnoreCase(provider)) {
            return createTencentProvider();
        }
        if (provider != null && !"mock".equalsIgnoreCase(provider)) {
            log.warn("未知的 serva.speech.provider={}，回退 mock", provider);
        }
        return new MockSpeechEvalProvider();
    }

    private SpeechEvalProvider createTencentProvider() {
        SpeechProperties.Tencent tencent = speechProperties.getTencent();
        if (isBlank(tencent.getSecretId()) || isBlank(tencent.getSecretKey())) {
            log.warn("serva.speech.provider=tencent 但未配置腾讯云密钥，评测调用将返回失败");
        }
        return new TencentSpeechEvalProvider(
                tencent.getSecretId(),
                tencent.getSecretKey(),
                tencent.getRegion(),
                speechProperties.getScoreCoeff());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}