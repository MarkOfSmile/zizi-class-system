package cn.fish.cloud.classbuddy.core.speech.support;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.SpeechErrorCode;
import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPhoneReportDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechSentenceReportDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordReportDTO;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 腾讯云口语评测（新版）完整报告解析器。
 *
 * <p>在 {@link SoeResultParser} 的分数与问题词规则之上，保留逐句、逐词与音素明细，
 * 供读/背整段评测报告展示。顶层总分优先取 {@code SuggestedScore}，缺失或为负时按
 * 准确度 60%、流利度 20%、完整度 20% 组合；分数不超过 1 时按比例换算为百分制。</p>
 */
public final class SoeReportParser {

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
    public SoeReportParser(int wordPassScore) {
        this.wordPassScore = wordPassScore;
    }

    /**
     * 解析一次整段评测的原始结果。
     *
     * @param referenceText 参考文本（用于接口校验，报告字段以原始结果为准）
     * @param rawResult     SDK 原始 JSON 字符串
     * @return 完整报告
     */
    public SpeechReportDTO parse(String referenceText, String rawResult) {
        if (rawResult == null || rawResult.isBlank()) {
            throw SpeechErrorCode.EVAL_RESULT_INVALID.toException();
        }
        try {
            JSONObject root = JSON.parseObject(rawResult);
            return doParse(root);
        }
        catch (BusinessException e) {
            throw e;
        }
        catch (RuntimeException e) {
            throw SpeechErrorCode.EVAL_RESULT_INVALID.toException();
        }
    }

    private SpeechReportDTO doParse(JSONObject root) {
        if (root == null) {
            throw SpeechErrorCode.EVAL_RESULT_INVALID.toException();
        }
        SpeechReportDTO report = new SpeechReportDTO();
        report.setScore(totalScore(root));
        report.setAccuracy(dimension(root.getDouble("PronAccuracy")));
        report.setFluency(dimension(root.getDouble("PronFluency")));
        report.setCompletion(dimension(root.getDouble("PronCompletion")));
        List<SpeechSentenceReportDTO> sentences = toSentences(root);
        report.setSentences(sentences);
        List<SpeechWordReportDTO> words = toWords(arrayOf(root, "Words"));
        report.setWords(words);
        if (!hasReferenceWord(words) && !sentencesHaveReferenceWord(sentences)) {
            throw SpeechErrorCode.AUDIO_NOT_RECOGNIZED.toException();
        }
        return report;
    }

    /**
     * 逐句结果：兼容 {@code Sentences} 与 {@code SentenceInfo} 两种数组字段。
     */
    private List<SpeechSentenceReportDTO> toSentences(JSONObject root) {
        JSONArray sentenceArray = arrayOf(root, "Sentences", "SentenceInfo");
        if (sentenceArray == null || sentenceArray.isEmpty()) {
            return new ArrayList<>();
        }
        List<SpeechSentenceReportDTO> sentences = new ArrayList<>(sentenceArray.size());
        int seq = 1;
        for (Object value : sentenceArray) {
            JSONObject item = asObject(value);
            if (item == null) {
                continue;
            }
            sentences.add(toSentence(item, seq));
            seq++;
        }
        return sentences;
    }

    private SpeechSentenceReportDTO toSentence(JSONObject item, int seq) {
        SpeechSentenceReportDTO sentence = new SpeechSentenceReportDTO();
        sentence.setSeq(seq);
        sentence.setText(firstString(item, "Sentence", "RefText", "Text"));
        sentence.setScore(sentenceScore(item));
        sentence.setAccuracy(dimension(item.getDouble("PronAccuracy")));
        sentence.setFluency(dimension(item.getDouble("PronFluency")));
        sentence.setCompletion(dimension(item.getDouble("PronCompletion")));
        sentence.setWords(toWords(arrayOf(item, "Words", "WordRsp")));
        sentence.setPhones(toPhones(item));
        return sentence;
    }

    /**
     * 逐词结果：兼容 {@code Words} 与 {@code WordRsp} 两种数组字段。
     */
    private List<SpeechWordReportDTO> toWords(JSONArray wordArray) {
        if (wordArray == null || wordArray.isEmpty()) {
            return new ArrayList<>();
        }
        List<SpeechWordReportDTO> words = new ArrayList<>(wordArray.size());
        for (Object value : wordArray) {
            JSONObject item = asObject(value);
            if (item == null) {
                continue;
            }
            words.add(toWord(item));
        }
        return words;
    }

    private SpeechWordReportDTO toWord(JSONObject item) {
        SpeechWordReportDTO word = new SpeechWordReportDTO();
        word.setWord(item.getString("Word"));
        word.setReferenceWord(stripReferenceSuffix(item.getString("ReferenceWord")));
        Integer accuracy = dimension(item.getDouble("PronAccuracy"));
        word.setAccuracy(accuracy);
        word.setFluency(dimension(item.getDouble("PronFluency")));
        Integer matchTag = item.getInteger("MatchTag");
        word.setMatchTag(matchTag == null ? null : String.valueOf(matchTag));
        word.setIssue(issueType(matchTag, accuracy));
        word.setPhones(toPhones(item));
        return word;
    }

    /**
     * 音素结果：兼容 {@code PhoneInfos}/{@code PhoneInfo}/{@code Phones}，
     * 其中 {@code PhoneInfo} 既可能是数组也可能是单个对象。
     */
    private List<SpeechPhoneReportDTO> toPhones(JSONObject item) {
        JSONArray phoneArray = arrayOf(item, "PhoneInfos", "PhoneInfo", "Phones");
        if (phoneArray == null || phoneArray.isEmpty()) {
            return new ArrayList<>();
        }
        List<SpeechPhoneReportDTO> phones = new ArrayList<>(phoneArray.size());
        for (Object value : phoneArray) {
            JSONObject phoneItem = asObject(value);
            if (phoneItem == null) {
                continue;
            }
            SpeechPhoneReportDTO phone = new SpeechPhoneReportDTO();
            phone.setPhone(phoneItem.getString("Phone"));
            phone.setReferencePhone(firstString(phoneItem, "ReferencePhone", "RefPhone"));
            phone.setAccuracy(dimension(phoneItem.getDouble("PronAccuracy")));
            phone.setStress(phoneItem.getInteger("Stress"));
            phones.add(phone);
        }
        return phones;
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

    /**
     * 单句总分：SuggestedScore 非负优先，否则按 PronAccuracy 换算，再否则 0。
     */
    private int sentenceScore(JSONObject item) {
        Double suggested = nonNegative(item.getDouble("SuggestedScore"));
        if (suggested != null) {
            return normalizeScore(suggested);
        }
        Double accuracy = nonNegative(item.getDouble("PronAccuracy"));
        return accuracy == null ? MIN_SCORE : normalizeScore(accuracy);
    }

    /**
     * 分项得分：负数或缺失返回 null，不超过 1 时按比例换算为百分制。
     */
    private static Integer dimension(Double value) {
        if (value == null || value < 0) {
            return null;
        }
        double normalized = value <= SCORE_RATIO_MAX ? value * 100 : value;
        return (int) Math.max(MIN_SCORE, Math.min(MAX_SCORE, Math.round(normalized)));
    }

    private static Double nonNegative(Double value) {
        return value == null || value < 0 ? null : value;
    }

    /**
     * 百分制换算：0~1 的比例乘以 100，四舍五入并收敛到 0~100。
     */
    private static int normalizeScore(double value) {
        double normalized = value <= SCORE_RATIO_MAX ? value * 100 : value;
        return (int) Math.max(MIN_SCORE, Math.min(MAX_SCORE, Math.round(normalized)));
    }

    /**
     * MatchTag 映射：0 匹配、1 多读、2 漏读、3 读错、4 未录入；0 与 4 再看单词准确度阈值。
     */
    private String issueType(Integer matchTag, Integer accuracy) {
        if (matchTag == null) {
            return IssueType.UNKNOWN.name();
        }
        IssueType issue = switch (matchTag) {
            case 0, 4 -> accuracy != null && accuracy < wordPassScore ? IssueType.MISREAD : IssueType.NONE;
            case 1 -> IssueType.EXTRA;
            case 2 -> IssueType.MISSING;
            case 3 -> IssueType.MISREAD;
            default -> IssueType.UNKNOWN;
        };
        return issue.name();
    }

    private static boolean hasReferenceWord(List<SpeechWordReportDTO> words) {
        if (words == null || words.isEmpty()) {
            return false;
        }
        for (SpeechWordReportDTO word : words) {
            if (word != null && !IssueType.EXTRA.name().equals(word.getIssue())) {
                return true;
            }
        }
        return false;
    }

    private static boolean sentencesHaveReferenceWord(List<SpeechSentenceReportDTO> sentences) {
        if (sentences == null || sentences.isEmpty()) {
            return false;
        }
        for (SpeechSentenceReportDTO sentence : sentences) {
            if (sentence != null && hasReferenceWord(sentence.getWords())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 读取数组字段；字段为单个对象时包装为单元素数组。
     */
    private static JSONArray arrayOf(JSONObject item, String... keys) {
        JSONArray empty = null;
        for (String key : keys) {
            Object value = item.get(key);
            if (value instanceof JSONArray array) {
                if (!array.isEmpty()) {
                    return array;
                }
                empty = empty == null ? array : empty;
            }
            else if (value instanceof JSONObject object) {
                JSONArray array = new JSONArray();
                array.add(object);
                return array;
            }
            else if (value instanceof List<?> list && !list.isEmpty()) {
                return new JSONArray(list);
            }
        }
        return empty;
    }

    private static JSONObject asObject(Object value) {
        if (value instanceof JSONObject object) {
            return object;
        }
        return null;
    }

    private static String firstString(JSONObject item, String... keys) {
        for (String key : keys) {
            String value = item.getString(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String stripReferenceSuffix(String referenceWord) {
        if (referenceWord == null) {
            return null;
        }
        return REFERENCE_SUFFIX.matcher(referenceWord).replaceFirst("");
    }
}
