package cn.fish.cloud.classbuddy.spike.speech;

import cn.fish.cloud.classbuddy.spike.speech.io.CsvManifestReader;
import cn.fish.cloud.classbuddy.spike.speech.io.ManifestReader;
import cn.fish.cloud.classbuddy.spike.speech.metrics.MetricsCalculator;
import cn.fish.cloud.classbuddy.spike.speech.metrics.MetricsSummary;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalMode;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalRequest;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.GroundTruthWord;
import cn.fish.cloud.classbuddy.spike.speech.model.ManifestEntry;
import cn.fish.cloud.classbuddy.spike.speech.model.WordResult;
import cn.fish.cloud.classbuddy.spike.speech.provider.MockProvider;
import cn.fish.cloud.classbuddy.spike.speech.provider.SpeechEvalProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpikeHarnessTest {

    // ---------- ManifestReader (JSONL) ----------

    @Test
    void manifestReaderParsesJsonlWithCommentsAndRelativeAudio(@TempDir Path dir) throws IOException {
        Path manifest = dir.resolve("manifest.jsonl");
        Files.writeString(manifest, """
                # comment line

                {"id":"a1","audio":"audio/a1.wav","referenceText":"hello world","evalMode":"SENTENCE","scoreCoeff":1.5,"groundTruth":[{"word":"world","type":"MISREAD"}],"notes":"n1"}
                {"id":"a2","audio":"/abs/path/a2.wav","referenceText":"i like it","evalMode":"WORD"}
                """, StandardCharsets.UTF_8);

        List<ManifestEntry> entries = new ManifestReader().read(manifest);
        assertEquals(2, entries.size());

        ManifestEntry e1 = entries.get(0);
        assertEquals("a1", e1.id());
        assertEquals(dir.resolve("audio/a1.wav").toString(), e1.audio());
        assertEquals(EvalMode.SENTENCE, e1.evalMode());
        assertEquals(1.5, e1.scoreCoeff());
        assertEquals(1, e1.groundTruth().size());
        assertTrue(e1.groundTruth().get(0).isError());

        ManifestEntry e2 = entries.get(1);
        assertEquals("/abs/path/a2.wav", e2.audio());
        assertEquals(EvalMode.WORD, e2.evalMode());
        assertTrue(e2.groundTruth().isEmpty());
        assertEquals(1.0, e2.scoreCoeff()); // 默认
    }

    @Test
    void manifestReaderRejectsMissingFields(@TempDir Path dir) throws IOException {
        Path bad = dir.resolve("bad.jsonl");
        Files.writeString(bad, "{\"id\":\"x\",\"referenceText\":\"hi\",\"evalMode\":\"SENTENCE\"}\n");
        assertThrows(IllegalArgumentException.class, () -> new ManifestReader().read(bad));

        Path badMode = dir.resolve("badmode.jsonl");
        Files.writeString(badMode,
                "{\"id\":\"x\",\"audio\":\"a.wav\",\"referenceText\":\"hi\",\"evalMode\":\"BOGUS\"}\n");
        assertThrows(IllegalArgumentException.class, () -> new ManifestReader().read(badMode));
    }

    // ---------- CsvManifestReader ----------

    @Test
    void csvReaderHandlesQuotesAndCommas(@TempDir Path dir) throws IOException {
        Path csv = dir.resolve("annotate.csv");
        Files.writeString(csv, """
                id,audio,reference_text,eval_mode,score_coeff,error_words,acceptable_words,notes
                csv-01,audio/c1.wav,hello world,SENTENCE,1.0,world:MISREAD|cat:MISSING,mat,"示例：含, 逗号"
                csv-02,audio/c2.wav,"i like reading, books every day",SENTENCE,1.0,,mat
                """, StandardCharsets.UTF_8);

        List<ManifestEntry> entries = new CsvManifestReader().read(csv);
        assertEquals(2, entries.size());

        ManifestEntry e1 = entries.get(0);
        assertEquals("csv-01", e1.id());
        assertEquals(dir.resolve("audio/c1.wav").toString(), e1.audio());
        // 2 个错词 (world:MISREAD, cat:MISSING) + 1 个可接受词 (mat) = 3
        assertEquals(3, e1.groundTruth().size());
        assertEquals(GroundTruthWord.TYPE_MISREAD,
                e1.groundTruth().get(0).type().toUpperCase());
        assertEquals(GroundTruthWord.TYPE_MISSING,
                e1.groundTruth().get(1).type().toUpperCase());
        assertEquals("示例：含, 逗号", e1.notes());

        ManifestEntry e2 = entries.get(1);
        // 引号内的逗号没有被切断
        assertEquals("i like reading, books every day", e2.referenceText());
        // acceptable_words -> type=OK
        assertEquals(1, e2.groundTruth().size());
        assertEquals(GroundTruthWord.TYPE_OK, e2.groundTruth().get(0).type());
        assertFalse(e2.groundTruth().get(0).isError());
    }

    @Test
    void csvReaderHandlesEscapedQuotes() {
        List<String> fields = cn.fish.cloud.classbuddy.spike.speech.io.CsvParser.parseLine(
                "a,\"say \"\"hi\"\"\",c");
        assertEquals(3, fields.size());
        assertEquals("a", fields.get(0));
        assertEquals("say \"hi\"", fields.get(1));
        assertEquals("c", fields.get(2));
    }

    // ---------- MockProvider 确定性 ----------

    @Test
    void mockProviderIsDeterministic() {
        SpeechEvalProvider provider = new MockProvider();
        assertEquals("mock", provider.name());
        assertFalse(provider.requiresAudio());

        EvalRequest req = new EvalRequest("clip1", Path.of("x.wav"),
                "hello world how are you", EvalMode.SENTENCE, 1.0,
                List.of(new GroundTruthWord("world", "MISREAD"),
                        new GroundTruthWord("hello", "OK")));

        EvalResult r1 = provider.evaluate(req);
        EvalResult r2 = provider.evaluate(req);

        assertEquals(r1, r2);
        assertTrue(r1.success());
        assertEquals(5, r1.elapsedMs());
        assertFalse(r1.rejected());
        assertEquals(5, r1.words().size());
        assertEquals("{\"mock\":true}", r1.rawResponse());

        // 分值规则：hello=OK->92, world=MISREAD->40, 其余 3 词未标注->85
        assertEquals(92.0, r1.words().get(0).score());
        assertEquals(40.0, r1.words().get(1).score());
        assertEquals(85.0, r1.words().get(2).score());
        assertEquals(85.0, r1.words().get(3).score());
        assertEquals(85.0, r1.words().get(4).score());
    }

    @Test
    void mockProviderScoreRules() {
        SpeechEvalProvider provider = new MockProvider();
        EvalRequest req = new EvalRequest("clip1", Path.of("x.wav"),
                "the cat sat", EvalMode.SENTENCE, null,
                List.of(new GroundTruthWord("cat", "PRONUNCIATION"),
                        new GroundTruthWord("sat", "OK")));
        EvalResult r = provider.evaluate(req);

        assertEquals(85.0, r.words().get(0).score()); // the: 未标注
        assertEquals(40.0, r.words().get(1).score()); // cat: 错词
        assertEquals(cn.fish.cloud.classbuddy.spike.speech.model.IssueType.PRONUNCIATION,
                r.words().get(1).issueType());
        assertEquals(92.0, r.words().get(2).score()); // sat: OK
        assertEquals(cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE,
                r.words().get(2).issueType());
    }

    // ---------- 指标 ----------

    @Test
    void alignmentLcs() {
        var ref = List.of("the", "cat", "sat", "on", "the", "mat");
        var hyp = List.of("the", "cat", "sit", "on", "the", "mat");
        int lcs = MetricsCalculator.lcsLength(ref, hyp);
        assertEquals(5, lcs);
    }

    @Test
    void normalizationKeepsAlphanumericAndApostrophe() {
        assertEquals("don't", MetricsCalculator.normalize("Don't!"));
        assertEquals("hello", MetricsCalculator.normalize("Hello,"));
        assertEquals("abc123", MetricsCalculator.normalize("ABC-123"));
        assertEquals("", MetricsCalculator.normalize("!!!"));
    }

    @Test
    void detectionMetricsAndFalsePositiveRate() {
        // 参考文本: "the cat sat on the mat"（5 个词去重后: the, cat, sat, on, mat）
        // ground truth: sat=PRONUNCIATION（错词）, mat=OK
        // provider: sat score=40 flagged, mat score=70 flagged（OK 误报）
        ManifestEntry entry = new ManifestEntry("c1", "a.wav",
                "the cat sat on the mat", EvalMode.SENTENCE, null,
                List.of(new GroundTruthWord("sat", "PRONUNCIATION"),
                        new GroundTruthWord("mat", "OK")),
                null);

        List<WordResult> words = List.of(
                new WordResult("the", "the", 85.0, "ok",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()),
                new WordResult("cat", "cat", 85.0, "ok",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()),
                new WordResult("sat", "sat", 40.0, "ok",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.PRONUNCIATION, null, null, List.of()),
                new WordResult("on", "on", 85.0, "ok",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()),
                new WordResult("the", "the", 85.0, "ok",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()),
                new WordResult("mat", "mat", 50.0, "ok",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()));

        EvalResult result = new EvalResult("mock", "c1", true, null, null, 10, false,
                69.0, 69.0, null, null, words, "{}");

        MetricsSummary s = new MetricsCalculator(60.0)
                .calculate(List.of(result), Map.of("c1", entry), 0.005);

        // 错词: truth={sat}, provider flagged={sat (issueType!=NONE), mat (score 50<60)}
        // TP=1 (sat), FP=1 (mat), FN=0
        assertEquals(1, s.detection().tp());
        assertEquals(1, s.detection().fp());
        assertEquals(0, s.detection().fn());
        assertEquals(0.5, s.detection().precision(), 1e-9);
        assertEquals(1.0, s.detection().recall(), 1e-9);

        // OK 词误报率: truth OK 词 = {mat}（1 个，去重），其中 flagged = 1 -> 1.0
        assertEquals(1.0, s.detection().falsePositiveRateOnOk(), 1e-9);

        // 对齐: ref=6 词, hyp=6 词, LCS=6 -> P=R=F1=1
        assertEquals(1.0, s.alignment().precision(), 1e-9);
        assertEquals(1.0, s.alignment().recall(), 1e-9);
        assertEquals(1.0, s.alignment().f1(), 1e-9);
    }

    @Test
    void scoreSeparationAucHandComputed() {
        // OK scores: 90, 80；error scores: 50, 70
        // pairs: (90,50)> (90,70)> (80,50)> (80,70)> => 4/4 -> AUC=1.0
        ManifestEntry entry = new ManifestEntry("c1", "a.wav",
                "cat sat", EvalMode.WORD, null,
                List.of(new GroundTruthWord("cat", "OK"),
                        new GroundTruthWord("sat", "PRONUNCIATION")),
                null);
        List<WordResult> words = List.of(
                new WordResult("cat", "cat", 90.0, "x",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()),
                new WordResult("sat", "sat", 50.0, "x",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.PRONUNCIATION, null, null, List.of()));
        EvalResult result = new EvalResult("mock", "c1", true, null, null, 10, false,
                null, null, null, null, words, "{}");

        MetricsSummary s = new MetricsCalculator(60.0)
                .calculate(List.of(result), Map.of("c1", entry), 0.005);
        assertEquals(1.0, s.separation().auc(), 1e-9);
        assertEquals(90.0, s.separation().okMean(), 1e-9);
        assertEquals(50.0, s.separation().errorMean(), 1e-9);
    }

    @Test
    void aucWithTies() {
        // OK: 90；error: 90, 50 -> P(ok>err)=0, P(eq)=1/2 -> AUC=(0 + 0.5*1)/2 = 0.25
        ManifestEntry entry = new ManifestEntry("c1", "a.wav",
                "cat sat", EvalMode.WORD, null,
                List.of(new GroundTruthWord("cat", "OK"),
                        new GroundTruthWord("sat", "MISSING")),
                null);
        List<WordResult> words = List.of(
                new WordResult("cat", "cat", 90.0, "x",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()),
                new WordResult("sat", "sat", 90.0, "x",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.MISSING, null, null, List.of()),
                new WordResult("sat", "sat", 50.0, "x",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()));
        EvalResult result = new EvalResult("mock", "c1", true, null, null, 10, false,
                null, null, null, null, words, "{}");

        MetricsSummary s = new MetricsCalculator(60.0)
                .calculate(List.of(result), Map.of("c1", entry), 0.005);
        // truth error 词 = {sat}（去重），provider 错词 = {sat}（90 MISSING flagged）+ sat(50<60)
        // 但 provider 词匹配按归一化词: sat 两条都被 flag -> providerError = {sat}
        // TP=1, FP=0, FN=0
        assertEquals(1, s.detection().tp());
        assertEquals(0, s.detection().fp());
        assertEquals(0, s.detection().fn());
        // AUC: ok=[90], error=[90,50]:
        // pairs = (90,90) equal, (90,50) ok>err
        // AUC = (1 + 0.5*1)/2 = 0.75
        assertEquals(0.75, s.separation().auc(), 1e-9);
    }

    @Test
    void separationNaWhenOneSideEmpty() {
        // cat=OK（有 OK 侧），错误侧为空 -> auc/errorMean 为 null
        ManifestEntry entry = new ManifestEntry("c1", "a.wav",
                "the cat", EvalMode.SENTENCE, null,
                List.of(new GroundTruthWord("cat", "OK")), null);
        List<WordResult> words = List.of(
                new WordResult("the", "the", 85.0, "x",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()),
                new WordResult("cat", "cat", 85.0, "x",
                        cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE, null, null, List.of()));
        EvalResult result = new EvalResult("mock", "c1", true, null, null, 10, false,
                null, null, null, null, words, "{}");

        MetricsSummary s = new MetricsCalculator(60.0)
                .calculate(List.of(result), Map.of("c1", entry), 0.005);
        assertNull(s.separation().auc());
        assertNull(s.separation().errorMean());
        // cat 是唯一 OK 词，score=85
        assertEquals(85.0, s.separation().okMean(), 1e-9);
    }

    @Test
    void latencyNearestRank() {
        // 延迟 p50/p95 由 summary 内部计算；这里验证 median 工具
        assertEquals(3.0, MetricsCalculator.median(List.of(1.0, 3.0, 5.0)), 1e-9);
        assertEquals(4.0, MetricsCalculator.median(List.of(1.0, 3.0, 5.0, 5.0)), 1e-9);
    }

    // ---------- AudioNormalizer ----------

    private static void writeWav(Path file, float sampleRate, int channels) throws IOException {
        AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
        byte[] data = new byte[(int) (sampleRate * channels * 2) * 1]; // 1 秒
        try (AudioInputStream ais = new AudioInputStream(
                new ByteArrayInputStream(data), format, data.length / format.getFrameSize())) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, file.toFile());
        }
    }

    @Test
    void audioNormalizerAccepts16kMono(@TempDir Path dir) throws IOException {
        Path wav = dir.resolve("good.wav");
        writeWav(wav, 16000f, 1);
        new cn.fish.cloud.classbuddy.spike.speech.audio.AudioNormalizer().checkFormat(wav);
        byte[] pcm = new cn.fish.cloud.classbuddy.spike.speech.audio.AudioNormalizer().readPcm(wav);
        assertTrue(pcm.length > 0);
    }

    @Test
    void audioNormalizerRejects8k(@TempDir Path dir) throws IOException {
        Path wav = dir.resolve("8k.wav");
        writeWav(wav, 8000f, 1);
        assertThrows(IllegalArgumentException.class, () ->
                new cn.fish.cloud.classbuddy.spike.speech.audio.AudioNormalizer().checkFormat(wav));
    }

    @Test
    void audioNormalizerRejectsStereo(@TempDir Path dir) throws IOException {
        Path wav = dir.resolve("stereo.wav");
        writeWav(wav, 16000f, 2);
        assertThrows(IllegalArgumentException.class, () ->
                new cn.fish.cloud.classbuddy.spike.speech.audio.AudioNormalizer().checkFormat(wav));
    }

    @Test
    void audioNormalizerRejectsMissingFile(@TempDir Path dir) {
        Path missing = dir.resolve("missing.wav");
        assertThrows(IOException.class, () ->
                new cn.fish.cloud.classbuddy.spike.speech.audio.AudioNormalizer().checkFormat(missing));
    }

    // ---------- SpikeRunner 端到端（mock + 临时目录） ----------

    @Test
    void runnerEndToEndWithMock(@TempDir Path dir) throws Exception {
        Path manifest = dir.resolve("manifest.jsonl");
        Files.writeString(manifest, """
                {"id":"c1","audio":"audio/c1.wav","referenceText":"the cat sat on the mat","evalMode":"SENTENCE","scoreCoeff":1.0,"groundTruth":[{"word":"sat","type":"PRONUNCIATION"},{"word":"mat","type":"OK"}]}
                {"id":"c2","audio":"audio/c2.wav","referenceText":"i like books","evalMode":"SENTENCE"}
                """, StandardCharsets.UTF_8);

        Path out = dir.resolve("out");
        String[] args = {
                "--manifest", manifest.toString(),
                "--provider", "mock",
                "--out", out.toString()
        };

        int exitCode = cn.fish.cloud.classbuddy.spike.speech.SpikeRunner.run(args);
        assertEquals(0, exitCode, "run 应返回 0");

        Path json = out.resolve("results-mock.json");
        Path csv = out.resolve("results-mock.csv");
        Path md = out.resolve("report-mock.md");

        assertTrue(Files.exists(json), "results-mock.json 应生成");
        assertTrue(Files.exists(csv), "results-mock.csv 应生成");
        assertTrue(Files.exists(md), "report-mock.md 应生成");

        String jsonText = Files.readString(json);
        assertTrue(jsonText.contains("\"clipId\" : \"c1\""));
        String csvText = Files.readString(csv);
        assertTrue(csvText.startsWith("clip_id,provider,success"));
        assertTrue(csvText.contains("c1"));
        String mdText = Files.readString(md);
        assertTrue(mdText.contains("mock"), "report 应含 provider 名");

        // CSV 表头列
        assertTrue(csvText.contains("total_score,accuracy_score,fluency_score,integrity_score"));
    }

    @Test
    void runRejectsUnknownProviderWithExitCode2() throws Exception {
        Path manifest = Path.of("/tmp/does-not-matter.jsonl");
        int exitCode = cn.fish.cloud.classbuddy.spike.speech.SpikeRunner.run(
                new String[]{"--manifest", manifest.toString(), "--provider", "bogus"});
        assertEquals(2, exitCode);
    }

    @Test
    void runHelpReturnsZero() throws Exception {
        int exitCode = cn.fish.cloud.classbuddy.spike.speech.SpikeRunner.run(new String[]{"--help"});
        assertEquals(0, exitCode);
    }

    @Test
    void createProviderRejectsUnknown() {
        assertThrows(IllegalArgumentException.class, () ->
                cn.fish.cloud.classbuddy.spike.speech.SpikeRunner.createProvider("bogus"));
    }

    @Test
    void parseArgsRejectsUnknownProvider() {
        assertThrows(IllegalArgumentException.class, () ->
                cn.fish.cloud.classbuddy.spike.speech.SpikeRunner.parseArgs(
                        new String[]{"--manifest", "m.jsonl", "--provider", "bogus"}));
    }

    @Test
    void parseArgsRequiresManifest() {
        assertThrows(IllegalArgumentException.class, () ->
                cn.fish.cloud.classbuddy.spike.speech.SpikeRunner.parseArgs(new String[]{}));
    }

    @Test
    void parseArgsDefaults() {
        var opts = cn.fish.cloud.classbuddy.spike.speech.SpikeRunner.parseArgs(
                new String[]{"--manifest", "m.jsonl"});
        assertEquals("mock", opts.provider());
        assertEquals("spike/out", opts.out());
        assertEquals(-1, opts.limit());
        assertEquals(60.0, opts.threshold(), 1e-9);
        assertEquals(0.005, opts.costPerCall(), 1e-9);
    }
}
