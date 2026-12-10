package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.config.SpeechProperties;
import cn.fish.cloud.classbuddy.core.speech.config.SpeechProviderConfiguration;
import cn.fish.cloud.classbuddy.core.speech.impl.MockSpeechEvalProvider;
import cn.fish.cloud.classbuddy.core.speech.impl.TencentSpeechEvalProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * 评测提供方工厂单元测试：默认 mock、腾讯配置切换、缺密钥不阻断。
 */
class SpeechProviderConfigurationTest {

    @Test
    void shouldDefaultToMockProvider() {
        SpeechEvalProvider provider = createProvider(new SpeechProperties());

        assertInstanceOf(MockSpeechEvalProvider.class, provider);
        assertEquals("mock", provider.name());
    }

    @Test
    void shouldCreateTencentProviderWhenConfigured() {
        SpeechProperties properties = new SpeechProperties();
        properties.setProvider("tencent");
        properties.getTencent().setSecretId("secret-id");
        properties.getTencent().setSecretKey("secret-key");

        SpeechEvalProvider provider = createProvider(properties);

        assertInstanceOf(TencentSpeechEvalProvider.class, provider);
        assertEquals("tencent", provider.name());
    }

    @Test
    void shouldNotFailWhenTencentKeysMissing() {
        SpeechProperties properties = new SpeechProperties();
        properties.setProvider("tencent");

        SpeechEvalProvider provider = createProvider(properties);

        assertInstanceOf(TencentSpeechEvalProvider.class, provider);
        assertEquals("tencent", provider.name());
    }

    @Test
    void shouldFallbackToMockForUnknownProvider() {
        SpeechProperties properties = new SpeechProperties();
        properties.setProvider("unknown-vendor");

        SpeechEvalProvider provider = createProvider(properties);

        assertInstanceOf(MockSpeechEvalProvider.class, provider);
    }

    private static SpeechEvalProvider createProvider(SpeechProperties properties) {
        return new SpeechProviderConfiguration(properties).speechEvalProvider();
    }
}