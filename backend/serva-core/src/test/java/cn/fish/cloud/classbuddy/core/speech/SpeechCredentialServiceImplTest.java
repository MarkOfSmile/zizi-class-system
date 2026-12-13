package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.speech.config.SpeechProperties;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechCredentialDTO;
import cn.fish.cloud.classbuddy.core.speech.impl.SpeechCredentialServiceImpl;
import cn.fish.cloud.classbuddy.core.speech.support.StsTokenClient.StsToken;
import cn.fish.cloud.classbuddy.core.speech.support.StsTokenClient.StsTokenRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 评测凭证单测：mock 结构、STS 成功与失败、密钥缺失与分钟级限流。
 */
class SpeechCredentialServiceImplTest {

    private SpeechProperties properties;

    @BeforeEach
    void setUp() {
        properties = new SpeechProperties();
        properties.setProvider("mock");
    }

    @Test
    void shouldReturnMockCredentialWithoutCallingSts() {
        SpeechCredentialServiceImpl service = new SpeechCredentialServiceImpl(properties, request -> {
            throw new AssertionError("mock 模式不应调用 STS");
        });

        SpeechCredentialDTO credential = service.credential(1L);

        assertEquals("mock", credential.getMode());
        assertNull(credential.getAppId());
        assertNull(credential.getSecretId());
        assertNull(credential.getSecretKey());
        assertNull(credential.getToken());
        assertNull(credential.getExpiredAt());
        assertEquals(1.0, credential.getScoreCoeff());
        assertEquals("16k_en", credential.getEngineType());
        assertEquals(1, credential.getEvalMode());
    }

    @Test
    void shouldRejectUnknownProviderInsteadOfFallingBackToMock() {
        properties.setProvider("unknown");
        SpeechCredentialServiceImpl service = new SpeechCredentialServiceImpl(properties, request -> {
            throw new AssertionError("未知 provider 不应调用 STS");
        });

        assertCode("18002", () -> service.credential(1L));
    }

    @Test
    void shouldRejectTwentyFirstCredentialInOneMinute() {
        SpeechCredentialServiceImpl service = new SpeechCredentialServiceImpl(properties, request -> {
            throw new AssertionError("mock 模式不应调用 STS");
        });

        for (int i = 0; i < 20; i++) {
            assertEquals("mock", service.credential(1L).getMode());
        }

        assertCode("18007", () -> service.credential(1L));
        assertEquals("mock", service.credential(2L).getMode());
    }

    @Test
    void shouldIssueTencentCredential() {
        properties.setProvider("tencent");
        properties.setScoreCoeff(1.5);
        properties.getTencent().setAppId("app-id");
        properties.getTencent().setSecretId("permanent-id");
        properties.getTencent().setSecretKey("permanent-key");
        properties.getTencent().setRegion("ap-shanghai");
        AtomicReference<StsTokenRequest> captured = new AtomicReference<>();
        SpeechCredentialServiceImpl service = new SpeechCredentialServiceImpl(properties, request -> {
            captured.set(request);
            return new StsToken("tmp-id", "tmp-key", "tmp-token", 1765500000L);
        });

        SpeechCredentialDTO credential = service.credential(1L);

        assertEquals("tencent", credential.getMode());
        assertEquals("app-id", credential.getAppId());
        assertEquals("tmp-id", credential.getSecretId());
        assertEquals("tmp-key", credential.getSecretKey());
        assertEquals("tmp-token", credential.getToken());
        assertEquals(Instant.ofEpochSecond(1765500000L).toString(), credential.getExpiredAt());
        assertEquals(1.5, credential.getScoreCoeff());
        assertEquals("16k_en", credential.getEngineType());
        assertEquals(1, credential.getEvalMode());

        StsTokenRequest request = captured.get();
        assertEquals("permanent-id", request.secretId());
        assertEquals("permanent-key", request.secretKey());
        assertEquals("ap-shanghai", request.region());
        assertEquals("SOE", request.name());
        assertEquals(1800, request.durationSeconds());
        assertTrue(request.policy().contains("soe:SpeakingAssessmentStream"));
    }

    @Test
    void shouldFallbackExpiredAtWhenStsDoesNotReturnIt() {
        properties.setProvider("tencent");
        properties.getTencent().setAppId("app-id");
        properties.getTencent().setSecretId("permanent-id");
        properties.getTencent().setSecretKey("permanent-key");
        SpeechCredentialServiceImpl service = new SpeechCredentialServiceImpl(properties,
                request -> new StsToken("tmp-id", "tmp-key", "tmp-token", null));

        SpeechCredentialDTO credential = service.credential(1L);

        assertTrue(Instant.parse(credential.getExpiredAt()).isAfter(Instant.now()));
    }

    @Test
    void shouldMapStsFailureTo18002() {
        properties.setProvider("tencent");
        properties.getTencent().setAppId("app-id");
        properties.getTencent().setSecretId("permanent-id");
        properties.getTencent().setSecretKey("permanent-key");
        SpeechCredentialServiceImpl service = new SpeechCredentialServiceImpl(properties, request -> {
            throw new IllegalStateException("STS 不可用");
        });

        assertCode("18002", () -> service.credential(1L));
    }

    @Test
    void shouldMapMissingKeyTo18002() {
        properties.setProvider("tencent");
        properties.getTencent().setAppId("app-id");
        SpeechCredentialServiceImpl service = new SpeechCredentialServiceImpl(properties, request -> {
            throw new AssertionError("密钥缺失不应调用 STS");
        });

        assertCode("18002", () -> service.credential(1L));
    }

    private static void assertCode(String expectedCode, Executable executable) {
        BusinessException exception = assertThrows(BusinessException.class, executable);
        assertEquals(expectedCode, exception.getCode());
    }
}
