package cn.fish.cloud.classbuddy.spike.speech;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalRequest;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.ManifestEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * .env 简单解析器：key=value，# 注释行忽略。Phase 1b 厂商密钥使用。
 */
public final class DotEnv {

    private DotEnv() {
    }

    /** 从 CWD 读 .env（不存在返回空 map，不报错）。 */
    public static Map<String, String> loadFromCwd() {
        return load(Path.of(".env"));
    }

    public static Map<String, String> load(Path file) {
        Map<String, String> env = new LinkedHashMap<>();
        if (!Files.exists(file)) {
            return env;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, eq).trim();
                String value = trimmed.substring(eq + 1).trim();
                // 去掉可选的 export 前缀和引号
                if (key.startsWith("export ")) {
                    key = key.substring("export ".length()).trim();
                }
                if (value.length() >= 2
                        && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                env.put(key, value);
            }
        } catch (IOException e) {
            // .env 读取失败不中断，只留空
        }
        return env;
    }
}
