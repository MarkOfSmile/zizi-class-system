package cn.fish.cloud.classbuddy.core.speech.support;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.SpeechErrorCode;
import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 腾讯云口语评测（新版）结果解析器。
 *
 * <p>解析 SDK 原始 JSON：总分优先取 {@code SuggestedScore}，缺失或为负取 {@code PronAccuracy}；
 * 分数不超过 1 时按 0~1 比例换算为百分制。单词按 {@code MatchTag} 映射问题类型，
 * 其中 0、4 由单词准确度与阈值判定读错；{@code ReferenceWord} 去掉 {@code _序号} 后缀后
 * 交给 {@link SpeechWordAligner} 对齐。多读词只计数，不进入问题词。</p>
 */
public final class SoeResultParser {

    /** ReferenceWord 末尾的序号后缀 */
    private static final Pattern REFERENCE_SUFFIX = Pattern.compile("_\\d+$");

    /** 视为 0~1 比例的最大原始分数 */
    private static final double SCORE_RATIO_MAX = 1.0;

    /** 百分制最低分 */
    private static final int MIN_SCORE = 0;

    /** 百分制最高分 */
    private static final int MAX_SCORE = 100;

    /** 缺少 SuggestedScore 时，准确度权重 */
    private static final double ACCURACY_WEIGHT = 0.6;

    /** 缺少 SuggestedScore 时，流利度权重 */
    private static final double FLUENCY_WEIGHT = 0.2;

    /** 缺少 SuggestedScore 时，完整度权重 */
    private static final double COMPLETION_WEIGHT = 0.2;

    /** 读错的单词准确度阈值 */
    private final int wordPassScore;

    /**
     * 构造解析器。
     *
     * @param wordPassScore 读错的单词准确度阈值
     */
    public SoeResultParser(int wordPassScore) {
        this.wordPassScore = wordPassScore;
    }

    /**
     * 解析一次评测的原始结果。
     *
     * @param referenceText 参考句
     * @param rawResult     SDK 原始 JSON 字符串
     * @param purpose       评测用途；两种用途的问题词都只含读错/漏读
     * @return 分数、问题词、逐词状态与多读处数
     */
    public SpeechEvaluationDTO parse(String referenceText, String rawResult, SpeechPurpose purpose) {
        if (rawResult == null || rawResult.isBlank()) {
            throw SpeechErrorCode.EVAL_RESULT_INVALID.toException();
        }
        try {
            JSONObject root = JSON.parseObject(rawResult);
            return doParse(referenceText, root, purpose);
        }
        catch (BusinessException e) {
            throw e;
        }
        catch (RuntimeException e) {
            throw SpeechErrorCode.EVAL_RESULT_INVALID.toException();
        }
    }

    private SpeechEvaluationDTO doParse(String referenceText, JSONObject root, SpeechPurpose purpose) {
        if (root == null) {
            throw SpeechErrorCode.EVAL_RESULT_INVALID.toException();
        }
        JSONArray wordArray = root.getJSONArray("Words");
        if (wordArray == null || wordArray.isEmpty()) {
            throw SpeechErrorCode.AUDIO_NOT_RECOGNIZED.toException();
        }
        int score = totalScore(root);
        List<SpeechWord> words = new ArrayList<>(wordArray.size());
        int extraCount = 0;
        boolean hasReferenceWord = false;
        for (int i = 0; i < wordArray.size(); i++) {
            JSONObject item = wordArray.getJSONObject(i);
            if (item == null) {
                continue;
            }
            SpeechWord word = toWord(item);
            if (word.issueType() == IssueType.EXTRA) {
                extraCount++;
            }
            else {
                hasReferenceWord = true;
            }
            words.add(word);
        }
        if (!hasReferenceWord) {
            throw SpeechErrorCode.AUDIO_NOT_RECOGNIZED.toException();
        }
        SpeechWordAligner.AlignedSpeech aligned = SpeechWordAligner.align(referenceText, words);
        SpeechEvaluationDTO dto = new SpeechEvaluationDTO(score, errorWords(aligned, purpose));
        dto.setWords(new ArrayList<>(aligned.words()));
        dto.setExtraCount(extraCount);
        return dto;
    }

    /**
     * 问题词：个人跟读与作业都只保留读错/漏读，多读只体现在 extraCount。
     */
    private List<SpeechErrorWordDTO> errorWords(SpeechWordAligner.AlignedSpeech aligned, SpeechPurpose purpose) {
        SpeechPurpose actual = purpose == null ? SpeechPurpose.SENTENCE : purpose;
        return switch (actual) {
            case SENTENCE, HOMEWORK -> aligned.problemWords();
        };
    }

    /**
     * 总分：优先使用腾讯 SuggestedScore；缺失或为负时，按 PronAccuracy 60%、
     * PronFluency 20%、PronCompletion 20% 组合；完全无法判定时结果不合法。
     */
    private int totalScore(JSONObject root) {
        Double suggested = nonNegative(root.getDouble("SuggestedScore"));
        if (suggested != null) {
            return normalizeScore(suggested);
        }
        Double accuracy = nonNegative(root.getDouble("PronAccuracy"));
        if (accuracy == null) {
            throw SpeechErrorCode.EVAL_RESULT_INVALID.toException();
        }
        Double fluency = nonNegative(root.getDouble("PronFluency"));
        Double completion = nonNegative(root.getDouble("PronCompletion"));
        double weighted = accuracy * ACCURACY_WEIGHT
                + (fluency == null ? accuracy : fluency) * FLUENCY_WEIGHT
                + (completion == null ? accuracy : completion) * COMPLETION_WEIGHT;
        return normalizeScore(weighted);
    }

    private static Double nonNegative(Double value) {
        return value == null || value < 0 ? null : value;
    }

    /**
     * 百分制换算：0~1 的比例乘以 100，四舍五入并收敛到 0~100。
     */
    private int normalizeScore(double value) {
        double normalized = value <= SCORE_RATIO_MAX ? value * 100 : value;
        return (int) Math.max(MIN_SCORE, Math.min(MAX_SCORE, Math.round(normalized)));
    }

    private SpeechWord toWord(JSONObject item) {
        Integer matchTag = item.getInteger("MatchTag");
        Double accuracy = wordAccuracy(item);
        return new SpeechWord(
                item.getString("Word"),
                stripReferenceSuffix(item.getString("ReferenceWord")),
                accuracy,
                matchTag == null ? null : String.valueOf(matchTag),
                issueType(matchTag, accuracy));
    }

    /**
     * 单词准确度：不超过 1 时按比例换算为百分制；负数或缺失视为未知。
     */
    private Double wordAccuracy(JSONObject item) {
        Double accuracy = item.getDouble("PronAccuracy");
        if (accuracy == null || accuracy < 0) {
            return null;
        }
        double normalized = accuracy <= SCORE_RATIO_MAX ? accuracy * 100 : accuracy;
        return Math.max(MIN_SCORE, Math.min(MAX_SCORE, normalized));
    }

    /**
     * MatchTag 映射：0 匹配、1 多读、2 漏读、3 读错、4 未录入；0 与 4 再看单词准确度阈值。
     */
    private IssueType issueType(Integer matchTag, Double accuracy) {
        if (matchTag == null) {
            return IssueType.UNKNOWN;
        }
        return switch (matchTag) {
            case 0, 4 -> accuracy != null && accuracy < wordPassScore ? IssueType.MISREAD : IssueType.NONE;
            case 1 -> IssueType.EXTRA;
            case 2 -> IssueType.MISSING;
            case 3 -> IssueType.MISREAD;
            default -> IssueType.UNKNOWN;
        };
    }

    private static String stripReferenceSuffix(String referenceWord) {
        if (referenceWord == null) {
            return null;
        }
        return REFERENCE_SUFFIX.matcher(referenceWord).replaceFirst("");
    }
}
