package cn.fish.cloud.classbuddy.spike.speech.provider;

import java.util.Map;

/**
 * Provider 工厂：根据命令行名称和环境变量创建评测适配器。
 *
 * <p>mock 不依赖任何密钥；tencent 需要 SecretId/SecretKey；xfyun 在 1b-2 接入。</p>
 */
public final class ProviderFactory {

    private ProviderFactory() {
    }

    public static SpeechEvalProvider create(String name, Map<String, String> env) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("provider 不能为空（mock/tencent/xfyun）");
        }
        return switch (name.trim().toLowerCase()) {
            case "mock" -> new MockProvider();
            case "tencent" -> new TencentProvider(
                    required(env, "TENCENT_SECRET_ID"),
                    required(env, "TENCENT_SECRET_KEY"),
                    valueOrDefault(env, "TENCENT_SOE_REGION", "ap-guangzhou"));
            case "xfyun" -> new XfyunProvider(
                    required(env, "XFYUN_APP_ID"),
                    required(env, "XFYUN_API_KEY"),
                    required(env, "XFYUN_API_SECRET"));
            default -> throw new IllegalArgumentException("未知 provider: " + name);
        };
    }

    private static String required(Map<String, String> env, String key) {
        String value = env == null ? null : env.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("缺少环境变量: " + key);
        }
        return value.trim();
    }

    private static String valueOrDefault(Map<String, String> env, String key, String defaultValue) {
        String value = env == null ? null : env.get(key);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
