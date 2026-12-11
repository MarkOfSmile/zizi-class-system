package cn.fish.cloud.classbuddy.core.speech.support;

import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordStatusDTO;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 逐词结果对齐器：把厂商词序列映射到参考句的原文词。
 *
 * <p>以快照参考句分词为准；按 {@code referenceWord}（无则用识别词）归一化后对齐，
 * 多读词忽略，缺失按顺序兜底；服务无法判定的词（UNKNOWN）按读错处理。
 * 输出永远与参考词一一对应，状态只取 CORRECT/MISREAD/MISSING。</p>
 */
public final class SpeechWordAligner {

    /** 读对状态 */
    public static final String CORRECT = "CORRECT";

    /** 读错状态 */
    public static final String MISREAD = "MISREAD";

    /** 漏读状态 */
    public static final String MISSING = "MISSING";

    private SpeechWordAligner() {
    }

    /**
     * 对齐逐词结果。
     *
     * @param referenceText 参考句
     * @param providerWords 厂商词结果
     * @return 对齐结果
     */
    public static AlignedSpeech align(String referenceText, List<SpeechWord> providerWords) {
        List<String> tokens = splitWords(referenceText);
        String[] statuses = new String[tokens.size()];
        if (tokens.isEmpty()) {
            return new AlignedSpeech(List.<SpeechWordStatusDTO>of(), List.<SpeechErrorWordDTO>of(), 0);
        }
        int cursor = 0;
        List<SpeechWord> words = providerWords == null ? List.of() : providerWords;
        for (SpeechWord word : words) {
            if (word == null || word.issueType() == IssueType.EXTRA) {
                continue;
            }
            String key = normalize(word.referenceWord());
            if (key.isEmpty()) {
                key = normalize(word.word());
            }
            int matched = key.isEmpty() ? -1 : findFrom(tokens, cursor, key);
            if (matched < 0) {
                if (cursor >= tokens.size()) {
                    break;
                }
                // 无法匹配到参考词：只有厂商明确标漏读才保留 MISSING，其余按读错处理
                statuses[cursor] = word.issueType() == IssueType.MISSING ? MISSING : MISREAD;
                cursor++;
                continue;
            }
            for (int i = cursor; i < matched; i++) {
                statuses[i] = MISSING;
            }
            statuses[matched] = toStatus(word.issueType());
            cursor = matched + 1;
        }
        for (int i = cursor; i < tokens.size(); i++) {
            if (statuses[i] == null) {
                statuses[i] = MISSING;
            }
        }
        return buildResult(tokens, statuses);
    }

    private static int findFrom(List<String> tokens, int from, String key) {
        for (int i = from; i < tokens.size(); i++) {
            if (normalize(tokens.get(i)).equals(key)) {
                return i;
            }
        }
        return -1;
    }

    private static AlignedSpeech buildResult(List<String> tokens, String[] statuses) {
        List<SpeechWordStatusDTO> words = new ArrayList<>(tokens.size());
        List<SpeechErrorWordDTO> problemWords = new ArrayList<>();
        int problemCount = 0;
        for (int i = 0; i < tokens.size(); i++) {
            String status = statuses[i] == null ? MISREAD : statuses[i];
            if (!CORRECT.equals(status) && !MISSING.equals(status)) {
                status = MISREAD;
            }
            words.add(new SpeechWordStatusDTO(tokens.get(i), status));
            if (!CORRECT.equals(status)) {
                problemCount++;
                if (!containsProblem(problemWords, tokens.get(i), status)) {
                    problemWords.add(new SpeechErrorWordDTO(tokens.get(i), status));
                }
            }
        }
        return new AlignedSpeech(words, problemWords, problemCount);
    }

    private static boolean containsProblem(List<SpeechErrorWordDTO> problemWords, String word, String status) {
        for (SpeechErrorWordDTO existing : problemWords) {
            if (existing.getWord().equals(word) && existing.getType().equals(status)) {
                return true;
            }
        }
        return false;
    }

    private static String toStatus(IssueType issueType) {
        if (issueType == IssueType.MISSING) {
            return MISSING;
        }
        if (issueType == IssueType.MISREAD || issueType == IssueType.UNKNOWN) {
            return MISREAD;
        }
        return CORRECT;
    }

    private static List<String> splitWords(String text) {
        List<String> tokens = new ArrayList<>();
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return tokens;
        }
        for (String token : value.split("\\s+")) {
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private static String normalize(String word) {
        if (word == null) {
            return "";
        }
        String lower = word.trim().toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if (Character.isLetterOrDigit(ch) || ch == '\'') {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    /**
     * 对齐结果。
     *
     * @param words        与参考词一一对应的逐词状态
     * @param problemWords 去重后的问题词（读错/漏读）
     * @param problemCount 问题词在句中的出现次数
     */
    public record AlignedSpeech(List<SpeechWordStatusDTO> words, List<SpeechErrorWordDTO> problemWords,
                                int problemCount) {
    }
}
