package cn.fish.cloud.classbuddy.spike.speech.provider;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderFactoryTest {

    @Test
    void mockNeedsNoEnv() {
        SpeechEvalProvider provider = ProviderFactory.create("mock", Map.of());
        assertEquals("mock", provider.name());
    }

    @Test
    void tencentRequiresSecretId() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ProviderFactory.create("tencent", Map.of("TENCENT_SECRET_KEY", "k")));
        assertTrue(error.getMessage().contains("TENCENT_SECRET_ID"));
    }

    @Test
    void createsTencentWithEnv() {
        SpeechEvalProvider provider = ProviderFactory.create("tencent",
                Map.of("TENCENT_SECRET_ID", "id", "TENCENT_SECRET_KEY", "key"));
        assertEquals("tencent", provider.name());
        assertTrue(provider.requiresAudio());
    }

    @Test
    void createsXfyunWithEnv() {
        SpeechEvalProvider provider = ProviderFactory.create("xfyun", Map.of(
                "XFYUN_APP_ID", "a", "XFYUN_API_KEY", "b", "XFYUN_API_SECRET", "c"));
        assertEquals("xfyun", provider.name());
        assertTrue(provider.requiresAudio());
    }

    @Test
    void xfyunRequiresAppId() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ProviderFactory.create("xfyun", Map.of(
                        "XFYUN_API_KEY", "b", "XFYUN_API_SECRET", "c")));
        assertTrue(error.getMessage().contains("XFYUN_APP_ID"));
    }

    @Test
    void unknownProvider() {
        assertThrows(IllegalArgumentException.class,
                () -> ProviderFactory.create("bogus", Map.of()));
    }
}
