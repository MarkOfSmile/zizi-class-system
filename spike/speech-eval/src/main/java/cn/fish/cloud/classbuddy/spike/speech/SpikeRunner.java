package cn.fish.cloud.classbuddy.spike.speech;

import cn.fish.cloud.classbuddy.spike.speech.io.CsvManifestReader;
import cn.fish.cloud.classbuddy.spike.speech.io.JsonSupport;
import cn.fish.cloud.classbuddy.spike.speech.io.ManifestReader;
import cn.fish.cloud.classbuddy.spike.speech.metrics.MetricsCalculator;
import cn.fish.cloud.classbuddy.spike.speech.metrics.MetricsSummary;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalMode;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalRequest;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.ManifestEntry;
import cn.fish.cloud.classbuddy.spike.speech.provider.ProviderFactory;
import cn.fish.cloud.classbuddy.spike.speech.provider.SpeechEvalProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Spike harness 入口。
 *
 * 用法：
 * <pre>
 * java -jar speech-eval-spike.jar \
 *   --manifest spike/data/manifest.example.jsonl \
 *   --provider mock \
 *   --out spike/out \
 *   [--limit n] [--threshold 60] [--cost-per-call 0.005]
 * </pre>
 */
public class SpikeRunner {

    private static final ObjectMapper MAPPER = JsonSupport.MAPPER.copy()
            .enable(SerializationFeature.INDENT_OUTPUT);

    public static void main(String[] args) {
        int exitCode;
        try {
            exitCode = run(args);
        } catch (Exception e) {
            System.err.println("运行失败: " + e.getMessage());
            exitCode = 1;
        }
        System.exit(exitCode);
    }

    /**
     * 完整执行一次 spike，返回 exit code（0 成功，2 用法错误，1 运行错误）。
     * 不调用 System.exit，可在测试内直接调用。
     */
    static int run(String[] args) throws Exception {
        Options opts;
        try {
            opts = parseArgs(args);
        } catch (HelpRequestedException e) {
            printUsage(System.out);
            return 0;
        } catch (IllegalArgumentException e) {
            System.err.println("参数错误: " + e.getMessage());
            printUsage(System.err);
            return 2;
        }

        Map<String, String> env = DotEnv.load(Path.of(opts.env()));
        SpeechEvalProvider provider = createProvider(opts.provider, env);

        List<ManifestEntry> entries = readManifest(opts.manifest);
        if (opts.limit > 0 && entries.size() > opts.limit) {
            entries = entries.subList(0, opts.limit);
        }

        List<EvalResult> results = new ArrayList<>();
        for (ManifestEntry entry : entries) {
            results.add(runOne(provider, entry, opts));
        }

        Map<String, ManifestEntry> byId = new LinkedHashMap<>();
        for (ManifestEntry e : entries) {
            byId.put(e.id(), e);
        }

        MetricsCalculator calculator = new MetricsCalculator(opts.threshold);
        MetricsSummary summary = calculator.calculate(results, byId, opts.costPerCall);

        Path outDir = Path.of(opts.out).toAbsolutePath().normalize();
        Files.createDirectories(outDir);
        writeResultsJson(outDir, provider.name(), results);
        writeResultsCsv(outDir, provider.name(), results);
        writeReportMd(outDir, provider.name(), results, summary, opts);

        System.out.printf(
                "provider=%s 成功=%d 失败=%d 样本=%d 输出目录=%s%n",
                provider.name(), summary.successClips(), summary.failureClips(),
                summary.totalClips(), outDir);
        return 0;
    }

    /** --help/--h 触发；run() 捕获后打印用法并返回 0。 */
    static class HelpRequestedException extends RuntimeException {
    }

    // ---------- CLI ----------

    record Options(String manifest, String provider, String out, String env,
                   int limit, double threshold, double costPerCall) {
    }

    static Options parseArgs(String[] args) {
        String manifest = null;
        String provider = "mock";
        String out = "spike/out";
        String env = ".env";
        int limit = -1;
        double threshold = 60.0;
        double costPerCall = 0.005;

        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            switch (a) {
                case "--manifest" -> manifest = requireValue(args, ++i, a);
                case "--provider" -> provider = requireValue(args, ++i, a);
                case "--out" -> out = requireValue(args, ++i, a);
                case "--env" -> env = requireValue(args, ++i, a);
                case "--limit" -> limit = Integer.parseInt(requireValue(args, ++i, a));
                case "--threshold" -> threshold = Double.parseDouble(requireValue(args, ++i, a));
                case "--cost-per-call" -> costPerCall = Double.parseDouble(requireValue(args, ++i, a));
                case "--help", "-h" -> {
                    throw new HelpRequestedException();
                }
                default -> throw new IllegalArgumentException("未知参数: " + a);
            }
        }
        if (manifest == null) {
            throw new IllegalArgumentException("缺少必填参数 --manifest <path>");
        }
        String normalized = provider.trim().toLowerCase();
        if (!normalized.equals("mock") && !normalized.equals("tencent") && !normalized.equals("xfyun")) {
            throw new IllegalArgumentException("未知 provider: " + provider + "（可选 mock/tencent/xfyun）");
        }
        return new Options(manifest, normalized, out, env, limit, threshold, costPerCall);
    }

    private static String requireValue(String[] args, int i, String flag) {
        if (i >= args.length) {
            throw new IllegalArgumentException("参数 " + flag + " 缺少值");
        }
        return args[i];
    }

    private static void printUsage(java.io.PrintStream out) {
        out.println("""
                用法:
                  --manifest <path>        manifest 文件 (.jsonl 或 .csv)，必填
                  --provider <name>        provider 名：mock/tencent/xfyun（默认 mock）
                  --env <path>             环境变量文件，默认 .env
                  --out <dir>              输出目录，默认 spike/out
                  --limit <n>              只跑前 n 条
                  --threshold <score>      错词检测分数阈值，默认 60
                  --cost-per-call <amount> 单次调用成本（美元），默认 0.005
                """);
    }

    static SpeechEvalProvider createProvider(String name) {
        return createProvider(name, Map.of());
    }

    static SpeechEvalProvider createProvider(String name, Map<String, String> env) {
        return ProviderFactory.create(name, env);
    }

    static List<ManifestEntry> readManifest(String path) throws IOException {
        Path p = Path.of(path).toAbsolutePath().normalize();
        if (!Files.exists(p)) {
            throw new IOException("manifest 文件不存在: " + p);
        }
        String lower = p.getFileName().toString().toLowerCase();
        List<ManifestEntry> entries;
        if (lower.endsWith(".jsonl")) {
            entries = new ManifestReader().read(p);
        } else if (lower.endsWith(".csv")) {
            entries = new CsvManifestReader().read(p);
        } else {
            throw new IOException("不支持的 manifest 类型（应为 .jsonl 或 .csv）: " + p);
        }
        if (entries.isEmpty()) {
            throw new IOException("manifest 为空: " + p);
        }
        return entries;
    }

    // ---------- 执行 ----------

    static EvalResult runOne(SpeechEvalProvider provider, ManifestEntry entry, Options opts) {
        if (provider.requiresAudio() && (entry.audio() == null || !Files.exists(Path.of(entry.audio())))) {
            return EvalResult.failure(provider.name(), entry.id(), "AUDIO_NOT_FOUND",
                    "音频文件不存在: " + entry.audio(), 0);
        }
        EvalRequest request = new EvalRequest(
                entry.id(),
                Path.of(entry.audio()),
                entry.referenceText(),
                entry.evalMode(),
                entry.scoreCoeff(),
                entry.groundTruth());
        try {
            return provider.evaluate(request);
        } catch (Exception e) {
            return EvalResult.failure(provider.name(), entry.id(), "PROVIDER_EXCEPTION",
                    e.getClass().getSimpleName() + ": " + e.getMessage(), 0);
        }
    }

    // ---------- 输出 ----------

    static void writeResultsJson(Path outDir, String providerName, List<EvalResult> results) throws IOException {
        Path file = outDir.resolve("results-" + providerName + ".json");
        MAPPER.writeValue(file.toFile(), results);
    }

    static void writeResultsCsv(Path outDir, String providerName, List<EvalResult> results) throws IOException {
        Path file = outDir.resolve("results-" + providerName + ".csv");
        StringBuilder sb = new StringBuilder();
        sb.append("clip_id,provider,success,rejected,total_score,accuracy_score,")
          .append("fluency_score,integrity_score,elapsed_ms,error_code,error_message,word_count\n");
        for (EvalResult r : results) {
            sb.append(csv(r.clipId())).append(',')
              .append(csv(r.provider())).append(',')
              .append(r.success()).append(',')
              .append(r.rejected()).append(',')
              .append(num(r.totalScore())).append(',')
              .append(num(r.accuracyScore())).append(',')
              .append(num(r.fluencyScore())).append(',')
              .append(num(r.integrityScore())).append(',')
              .append(r.elapsedMs()).append(',')
              .append(csv(r.errorCode())).append(',')
              .append(csv(r.errorMessage())).append(',')
              .append(r.words() == null ? 0 : r.words().size())
              .append('\n');
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    private static String num(Double d) {
        return d == null ? "" : String.valueOf(d);
    }

    private static String csv(String s) {
        if (s == null) {
            return "";
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    static void writeReportMd(Path outDir, String providerName, List<EvalResult> results,
                              MetricsSummary summary, Options opts) throws IOException {
        Path file = outDir.resolve("report-" + providerName + ".md");
        StringBuilder sb = new StringBuilder();
        sb.append("# 语音评测 spike 运行报告（provider: ").append(providerName).append("）\n\n");
        sb.append("- 运行时间: ").append(java.time.LocalDateTime.now()).append('\n');
        sb.append("- manifest: ").append(opts.manifest()).append('\n');
        sb.append("- provider: ").append(providerName).append('\n');
        sb.append("- 错词检测阈值: ").append(opts.threshold()).append('\n');
        sb.append("- costPerCall: ").append(opts.costPerCall()).append('\n');
        sb.append('\n');
        sb.append(summary.toMarkdown()).append('\n');
        sb.append("## 每条 clip 摘要\n\n");
        sb.append("| clip_id | success | total_score | 词数 | elapsed_ms | error |\n");
        sb.append("|---|---|---|---|---|---|\n");
        for (EvalResult r : results) {
            sb.append('|').append(r.clipId())
              .append('|').append(r.success())
              .append('|').append(r.totalScore() == null ? "N/A" : String.format("%.1f", r.totalScore()))
              .append('|').append(r.words() == null ? 0 : r.words().size())
              .append('|').append(r.elapsedMs())
              .append('|').append(r.success() ? "" : (r.errorCode() + ": " + r.errorMessage()))
              .append("|\n");
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }
}
