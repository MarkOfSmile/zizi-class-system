package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalRequest;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.GroundTruthWord;
import cn.fish.cloud.classbuddy.spike.speech.model.IssueType;
import cn.fish.cloud.classbuddy.spike.speech.model.WordResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mock provider：不访问网络、不读音频，按 ground truth 生成确定性结果。
 *
 * 规则（对 referenceText 按空白分词）：
 *  - 词在 groundTruth 且 type != OK -> score=40 + 对应 issueType；
 *  - 词在 groundTruth 且 type == OK -> score=92 + NONE；
 *  - 未标注                        -> score=85 + NONE。
 */
public class MockProvider implements SpeechEvalProvider {

    public static final double ERROR_SCORE = 40.0;
    public static final double OK_SCORE = 92.0;
    public static final double UNANNOTATED_SCORE = 85.0;

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public boolean requiresAudio() {
        return false;
    }

    @Override
    public EvalResult evaluate(EvalRequest request) {
        long start = System.nanoTime();

        Map<String, GroundTruthWord> truth = new HashMap<>();
        if (request.groundTruth() != null) {
            for (GroundTruthWord w : request.groundTruth()) {
                if (w != null && w.word() != null) {
                    truth.put(norm(w.word()), w);
                }
            }
        }

        List<WordResult> words = new ArrayList<>();
        String text = request.referenceText() == null ? "" : request.referenceText();
        for (String token : text.trim().split("\\s+")) {
            if (token.isBlank()) {
                continue;
            }
            GroundTruthWord gt = truth.get(norm(token));
            double score;
            IssueType issueType;
            if (gt != null && gt.isError()) {
                score = ERROR_SCORE;
                IssueType it = gt.issueType();
                issueType = (it == IssueType.UNKNOWN) ? IssueType.UNKNOWN : it;
            } else if (gt != null) {
                score = OK_SCORE;
                issueType = IssueType.NONE;
            } else {
                score = UNANNOTATED_SCORE;
                issueType = IssueType.NONE;
            }
            words.add(new WordResult(token, token, score, "matched", issueType, null, null, List.of()));
        }

        long elapsedMs = 5; // 固定，保证可重复
        return new EvalResult(
                name(),
                request.clipId(),
                true,
                null,
                null,
                elapsedMs,
                false,
                avg(words.stream().mapToDouble(WordResult::score).toArray()),
                avg(words.stream().mapToDouble(WordResult::score).toArray()),
                null,
                null,
                words,
                "{\"mock\":true}");
    }

    private static Double avg(double[] values) {
        if (values.length == 0) {
            return null;
        }
        double sum = 0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.length;
    }

    private static String norm(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
