package cn.fish.cloud.classbuddy.spike.speech.io;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 共享 Jackson ObjectMapper（spike 工程内部统一配置）。
 */
public final class JsonSupport {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonSupport() {
    }
}
