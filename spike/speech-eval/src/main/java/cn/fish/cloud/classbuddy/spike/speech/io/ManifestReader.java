package cn.fish.cloud.classbuddy.spike.speech.io;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalMode;
import cn.fish.cloud.classbuddy.spike.speech.model.GroundTruthWord;
import cn.fish.cloud.classbuddy.spike.speech.model.ManifestEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 读取 JSONL manifest（每行一个 JSON 对象）。
 *  - 跳过空行与以 # 开头的注释行；
 *  - audio 相对路径相对于 manifest 文件父目录解析，绝对路径直接用；
 *  - 校验必填字段（id / audio / referenceText / evalMode）。
 */
public class ManifestReader {

    public List<ManifestEntry> read(Path manifestPath) throws IOException {
        Path absManifest = manifestPath.toAbsolutePath().normalize();
        Path baseDir = absManifest.getParent();
        List<ManifestEntry> entries = new ArrayList<>();

        for (String line : Files.readAllLines(absManifest, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            entries.add(parseLine(trimmed, baseDir, absManifest.toString()));
        }
        return entries;
    }

    ManifestEntry parseLine(String json, Path baseDir, String manifestFile) {
        Map<String, Object> map;
        try {
            map = JsonSupport.MAPPER.readValue(json,
                    new com.fasterxml.jackson.core.type.TypeReference<LinkedHashMap<String, Object>>() {
                    });
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    manifestFile + ": 无法解析 JSONL 行: " + e.getMessage(), e);
        }

        String id = str(map.get("id"));
        String audio = str(map.get("audio"));
        String referenceText = str(map.get("referenceText"));
        String evalModeStr = str(map.get("evalMode"));

        require(id != null, "id");
        require(audio != null, "audio");
        require(referenceText != null, "referenceText");
        require(evalModeStr != null, "evalMode");

        EvalMode evalMode;
        try {
            evalMode = EvalMode.parse(evalModeStr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    manifestFile + ": id=" + id + " 的 evalMode 无效: " + evalModeStr);
        }

        Double scoreCoeff = dbl(map.get("scoreCoeff"));
        if (scoreCoeff == null) {
            scoreCoeff = 1.0; // 缺省 1.0
        }
        List<GroundTruthWord> groundTruth = readGroundTruth(map.get("groundTruth"), id, manifestFile);
        String notes = str(map.get("notes"));

        Path audioPath = Path.of(audio);
        Path resolved = audioPath.isAbsolute() ? audioPath : baseDir.resolve(audio).normalize();

        return new ManifestEntry(id, resolved.toString(), referenceText, evalMode,
                scoreCoeff, groundTruth, notes);
    }

    @SuppressWarnings("unchecked")
    private List<GroundTruthWord> readGroundTruth(Object raw, String id, String manifestFile) {
        if (raw == null) {
            return List.of();
        }
        if (!(raw instanceof List<?> list)) {
            throw new IllegalArgumentException(
                    manifestFile + ": id=" + id + " 的 groundTruth 必须是数组");
        }
        List<GroundTruthWord> result = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?>)) {
                throw new IllegalArgumentException(
                        manifestFile + ": id=" + id + " groundTruth 元素必须是 {word,type}");
            }
            Map<String, Object> m = (Map<String, Object>) item;
            String word = str(m.get("word"));
            String type = str(m.get("type"));
            require(word != null, "groundTruth[].word (id=" + id + ")");
            require(type != null, "groundTruth[].type (id=" + id + ")");
            String upper = type.toUpperCase(Locale.ROOT);
            if (!upper.equals(GroundTruthWord.TYPE_OK)
                    && !upper.equals(GroundTruthWord.TYPE_MISREAD)
                    && !upper.equals(GroundTruthWord.TYPE_MISSING)
                    && !upper.equals(GroundTruthWord.TYPE_EXTRA)
                    && !upper.equals(GroundTruthWord.TYPE_PRONUNCIATION)) {
                throw new IllegalArgumentException(
                        manifestFile + ": id=" + id + " groundTruth type 无效: " + type);
            }
            result.add(new GroundTruthWord(word, upper));
        }
        return result;
    }

    private static void require(boolean ok, String field) {
        if (!ok) {
            throw new IllegalArgumentException("manifest 缺少必填字段: " + field);
        }
    }

    private static String str(Object o) {
        return o == null ? null : o.toString().trim();
    }

    private static Double dbl(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return Double.parseDouble(o.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
