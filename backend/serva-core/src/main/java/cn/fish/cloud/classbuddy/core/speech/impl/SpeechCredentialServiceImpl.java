package cn.fish.cloud.classbuddy.core.speech.impl;

import cn.fish.cloud.classbuddy.core.errorcode.SpeechErrorCode;
import cn.fish.cloud.classbuddy.core.speech.SpeechCredentialService;
import cn.fish.cloud.classbuddy.core.speech.config.SpeechProperties;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechCredentialDTO;
import cn.fish.cloud.classbuddy.core.speech.support.StsTokenClient;
import cn.fish.cloud.classbuddy.core.speech.support.StsTokenClient.StsToken;
import cn.fish.cloud.classbuddy.core.speech.support.StsTokenClient.StsTokenRequest;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 端侧评测凭证实现。
 *
 * <p>tencent 模式调用 STS 签发有效期默认 1800 秒、只授权
 * {@code soe:SpeakingAssessmentStream} 的临时凭证；mock 仅供自动化测试，只返回评测参数。
 * 同一用户每分钟的申请次数记录在本地 Caffeine 缓存中，超限返回 18007。</p>
 */
@Service
@RequiredArgsConstructor
public class SpeechCredentialServiceImpl implements SpeechCredentialService {

    /** mock 模式 */
    private static final String MODE_MOCK = "mock";

    /** 腾讯模式 */
    private static final String MODE_TENCENT = "tencent";

    /** 英文评测引擎 */
    private static final String ENGINE_TYPE = "16k_en";

    /** 句子评测模式 */
    private static final int EVAL_MODE = 1;

    /** STS 凭证名称 */
    private static final String STS_NAME = "SOE";

    /** STS 策略：只授权口语评测流 */
    private static final String STS_POLICY = "{\"version\":\"2.0\",\"statement\":[{\"effect\":\"allow\","
            + "\"action\":\"soe:SpeakingAssessmentStream\",\"resource\":\"*\"}]}";

    /** 限流窗口（分钟） */
    private static final long RATE_WINDOW_MINUTES = 1L;

    /** 限流计数器数量上限 */
    private static final long RATE_CACHE_MAX_SIZE = 100_000L;

    /** 默认凭证有效期（秒） */
    private static final int DEFAULT_TTL_SECONDS = 1800;

    /** 默认地域 */
    private static final String DEFAULT_REGION = "ap-guangzhou";

    private final SpeechProperties speechProperties;

    private final StsTokenClient stsTokenClient;

    /** 用户维度的分钟级申请计数 */
    private final Cache<Long, AtomicInteger> rateCounters = Caffeine.newBuilder()
            .expireAfterWrite(RATE_WINDOW_MINUTES, TimeUnit.MINUTES)
            .maximumSize(RATE_CACHE_MAX_SIZE)
            .build();

    @Override
    public SpeechCredentialDTO credential(Long userId) {
        if (userId == null) {
            throw SpeechErrorCode.EVAL_PARAM_INVALID.toException();
        }
        checkRateLimit(userId);
        String provider = speechProperties.getProvider();
        if (MODE_MOCK.equalsIgnoreCase(provider)) {
            return mockCredential();
        }
        if (!MODE_TENCENT.equalsIgnoreCase(provider)) {
            throw SpeechErrorCode.EVAL_SERVICE_UNAVAILABLE.toException();
        }
        return tencentCredential();
    }

    /**
     * 分钟窗口内超过配置次数时返回 18007。
     */
    private void checkRateLimit(Long userId) {
        int limit = speechProperties.getCredentialRateLimitPerMinute();
        int count = rateCounters.get(userId, key -> new AtomicInteger()).incrementAndGet();
        if (count > limit) {
            throw SpeechErrorCode.CREDENTIAL_RATE_LIMITED.toException();
        }
    }

    private SpeechCredentialDTO mockCredential() {
        SpeechCredentialDTO credential = baseCredential();
        credential.setMode(MODE_MOCK);
        return credential;
    }

    private SpeechCredentialDTO tencentCredential() {
        SpeechProperties.Tencent tencent = speechProperties.getTencent();
        if (isBlank(tencent.getAppId()) || isBlank(tencent.getSecretId()) || isBlank(tencent.getSecretKey())) {
            throw SpeechErrorCode.EVAL_SERVICE_UNAVAILABLE.toException();
        }
        int ttl = speechProperties.getCredentialTtlSeconds() > 0
                ? speechProperties.getCredentialTtlSeconds() : DEFAULT_TTL_SECONDS;
        StsToken token;
        try {
            token = stsTokenClient.issue(new StsTokenRequest(
                    tencent.getSecretId(),
                    tencent.getSecretKey(),
                    isBlank(tencent.getRegion()) ? DEFAULT_REGION : tencent.getRegion(),
                    STS_NAME,
                    STS_POLICY,
                    ttl));
        }
        catch (Exception e) {
            throw SpeechErrorCode.EVAL_SERVICE_UNAVAILABLE.toException();
        }
        if (token == null || isBlank(token.secretId()) || isBlank(token.secretKey()) || isBlank(token.token())) {
            throw SpeechErrorCode.EVAL_SERVICE_UNAVAILABLE.toException();
        }
        SpeechCredentialDTO credential = baseCredential();
        credential.setMode(MODE_TENCENT);
        credential.setAppId(tencent.getAppId());
        credential.setSecretId(token.secretId());
        credential.setSecretKey(token.secretKey());
        credential.setToken(token.token());
        credential.setExpiredAt(expiredAt(token.expiredTime(), ttl));
        return credential;
    }

    private SpeechCredentialDTO baseCredential() {
        SpeechCredentialDTO credential = new SpeechCredentialDTO();
        credential.setScoreCoeff(speechProperties.getScoreCoeff());
        credential.setEngineType(ENGINE_TYPE);
        credential.setEvalMode(EVAL_MODE);
        return credential;
    }

    /**
     * 过期时间转 ISO-8601；STS 未返回时按有效期兜底。
     */
    private static String expiredAt(Long expiredTime, int ttl) {
        long epochSecond = expiredTime == null || expiredTime <= 0
                ? Instant.now().getEpochSecond() + ttl : expiredTime;
        return Instant.ofEpochSecond(epochSecond).toString();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
