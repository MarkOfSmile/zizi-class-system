package cn.fish.cloud.classbuddy.core.speech.impl;

import cn.fish.cloud.classbuddy.core.speech.SpeechEvalProvider;
import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalRequest;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;

import java.util.ArrayList;
import java.util.List;

/**
 * Mock 评测提供方：不读音频、不联网、结果确定，供开发与自动化测试使用。
 *
 * <p>默认（个人跟读）：总分固定 88；参考文本按空白分词，词数 ≥3 时把最长词（等长取首个）
 * 标记为 MISREAD 且该词 50 分，其余词 88 分；词数 &lt;3 时不产生错词。</p>
 *
 * <p>作业模式：按录音时长确定性返回，&lt;2.5 秒全词 CORRECT，≥2.5 秒把最长词标为 MISREAD，
 * 便于联调时通过短/长录音覆盖全对与有错两种结果。</p>
 */
public class MockSpeechEvalProvider implements SpeechEvalProvider {

    /** mock 固定总分 */
    public static final double TOTAL_SCORE = 88.0;

    /** 错词得分 */
    public static final double MISREAD_SCORE = 50.0;

    /** 触发错词的最少词数（默认模式） */
    private static final int MIN_WORDS_FOR_ERROR = 3;

    /** 作业模式触发错词的录音时长阈值（毫秒） */
    public static final long HOMEWORK_ERROR_DURATION_MS = 2500L;

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public SpeechEvalResult evaluate(SpeechEvalRequest request) {
        String text = request == null || request.referenceText() == null
                ? "" : request.referenceText().trim();
        List<String> tokens = splitWords(text);
        int misreadIndex = misreadIndex(request, tokens);
        List<SpeechWord> words = new ArrayList<>(tokens.size());
        for (int i = 0; i < tokens.size(); i++) {
            boolean misread = i == misreadIndex;
            words.add(new SpeechWord(
                    tokens.get(i),
                    tokens.get(i),
                    misread ? MISREAD_SCORE : TOTAL_SCORE,
                    null,
                    misread ? IssueType.MISREAD : IssueType.NONE));
        }
        return SpeechEvalResult.success(TOTAL_SCORE, words);
    }

    private static int misreadIndex(SpeechEvalRequest request, List<String> tokens) {
        if (tokens.isEmpty()) {
            return -1;
        }
        if (request != null && request.purpose() == SpeechPurpose.HOMEWORK) {
            Long durationMs = request.durationMs();
            boolean hasError = durationMs != null && durationMs >= HOMEWORK_ERROR_DURATION_MS;
            return hasError ? longestIndex(tokens) : -1;
        }
        return tokens.size() >= MIN_WORDS_FOR_ERROR ? longestIndex(tokens) : -1;
    }

    private static List<String> splitWords(String text) {
        List<String> tokens = new ArrayList<>();
        if (text.isEmpty()) {
            return tokens;
        }
        for (String token : text.split("\\s+")) {
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    /**
     * 返回最长词的索引；等长时保留首个。
     */
    private static int longestIndex(List<String> tokens) {
        int index = 0;
        for (int i = 1; i < tokens.size(); i++) {
            if (tokens.get(i).length() > tokens.get(index).length()) {
                index = i;
            }
        }
        return index;
    }
}
