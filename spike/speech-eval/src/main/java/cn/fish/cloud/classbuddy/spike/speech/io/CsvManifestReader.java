package cn.fish.cloud.classbuddy.spike.speech.io;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalMode;
import cn.fish.cloud.classbuddy.spike.speech.model.GroundTruthWord;
import cn.fish.cloud.classbuddy.spike.speech.model.ManifestEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 读取 CSV 标注模板（annotate-template.csv）。
 *
 * 列：id,audio,reference_text,eval_mode,score_coeff,error_words,acceptable_words,notes
 *  - error_words 格式：word:MISREAD|word2:MISSING；
 *  - acceptable_words 格式：word|word2（转成 type=OK）。
 */
public class CsvManifestReader {

    public static final String[] HEADER = {
            "id", "audio", "reference_text", "eval_mode",
            "score_coeff", "error_words", "acceptable_words", "notes"
    };

    public List<ManifestEntry> read(Path csvPath) throws IOException {
        Path abs = csvPath.toAbsolutePath().normalize();
        Path baseDir = abs.getParent();
        List<ManifestEntry> entries = new ArrayList<>();

        List<String> lines = Files.readAllLines(abs, StandardCharsets.UTF_8);
        Map<String, Integer> colIndex = null;

        for (String rawLine : lines) {
            String line = rawLine;
            if (line.endsWith("\r")) {
                line = line.substring(0, line.length() - 1);
            }
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            List<String> fields = CsvParser.parseLine(line);
            if (colIndex == null) {
                colIndex = buildHeaderIndex(fields, abs.toString());
                continue;
            }
            entries.add(parseRow(fields, colIndex, baseDir, abs.toString()));
        }
        return entries;
    }

    private static String field(List<String> fields, Map<String, Integer> colIndex, String col) {
        Integer i = colIndex.get(col);
        if (i == null) {
            return "";
        }
        return i < fields.size() ? fields.get(i).trim() : "";
    }

    private Map<String, Integer> buildHeaderIndex(List<String> header, String file) {
        Map<String, Integer> idx = new java.util.LinkedHashMap<>();
        for (int i = 0; i < header.size(); i++) {
            idx.put(header.get(i).trim().toLowerCase(), i);
        }
        for (String col : HEADER) {
            if (!idx.containsKey(col)) {
                throw new IllegalArgumentException(file + ": CSV 缺少必需列 " + col);
            }
        }
        return idx;
    }

    private ManifestEntry parseRow(List<String> fields, Map<String, Integer> colIndex,
                                   Path baseDir, String file) {
        String id = field(fields, colIndex, "id");
        String audio = field(fields, colIndex, "audio");
        String referenceText = field(fields, colIndex, "reference_text");
        String evalModeStr = field(fields, colIndex, "eval_mode");
        String scoreCoeffStr = field(fields, colIndex, "score_coeff");
        String errorWords = field(fields, colIndex, "error_words");
        String acceptableWords = field(fields, colIndex, "acceptable_words");
        String notes = field(fields, colIndex, "notes");

        if (id.isEmpty()) {
            throw new IllegalArgumentException(file + ": CSV 行缺少 id");
        }
        if (audio.isEmpty()) {
            throw new IllegalArgumentException(file + ": id=" + id + " 缺少 audio");
        }
        if (referenceText.isEmpty()) {
            throw new IllegalArgumentException(file + ": id=" + id + " 缺少 reference_text");
        }

        EvalMode evalMode;
        try {
            evalMode = EvalMode.parse(evalModeStr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    file + ": id=" + id + " 的 eval_mode 无效: " + evalModeStr);
        }

        List<GroundTruthWord> groundTruth = new ArrayList<>();
        if (!errorWords.isEmpty()) {
            for (String part : errorWords.split("\\|")) {
                String p = part.trim();
                if (p.isEmpty()) {
                    continue;
                }
                int sep = p.lastIndexOf(':');
                if (sep <= 0) {
                    throw new IllegalArgumentException(
                            file + ": id=" + id + " error_words 片段无效（应为 word:TYPE）: " + p);
                }
                String word = p.substring(0, sep).trim();
                String type = p.substring(sep + 1).trim().toUpperCase();
                groundTruth.add(new GroundTruthWord(word, type));
            }
        }
        if (!acceptableWords.isEmpty()) {
            for (String part : acceptableWords.split("\\|")) {
                String w = part.trim();
                if (!w.isEmpty()) {
                    groundTruth.add(new GroundTruthWord(w, GroundTruthWord.TYPE_OK));
                }
            }
        }

        Double scoreCoeff = scoreCoeffStr.isEmpty() ? 1.0 : Double.parseDouble(scoreCoeffStr);

        Path audioPath = Path.of(audio);
        Path resolved = audioPath.isAbsolute() ? audioPath : baseDir.resolve(audio).normalize();

        return new ManifestEntry(id, resolved.toString(), referenceText, evalMode,
                scoreCoeff, groundTruth, notes.isEmpty() ? null : notes);
    }
}
