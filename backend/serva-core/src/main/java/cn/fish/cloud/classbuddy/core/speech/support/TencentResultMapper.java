package cn.fish.cloud.classbuddy.core.speech.support;

import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessResponse;
import com.tencentcloudapi.soe.v20180724.models.WordRsp;

import java.util.ArrayList;
import java.util.List;

/**
 * 腾讯 SOE 响应转换为统一评测结果。
 *
 * <p>只解析 Status=Finished 的最终响应；总分优先 SuggestedScore，缺失时用 PronAccuracy，
 * 四舍五入并收敛到 0~100。PronAccuracy 为负表示无法判定：单词分置空并标记 UNKNOWN，
 * 不能当 0 分。MatchTag 映射：0 匹配、1 多读、2 漏读、3 读错、其他 UNKNOWN。</p>
 */
public final class TencentResultMapper {

    /** 未完成的响应状态 */
    private static final String STATUS_FINISHED = "Finished";

    private static final double MIN_SCORE = 0.0;

    private static final double MAX_SCORE = 100.0;

    private TencentResultMapper() {
    }

    /**
     * 转换腾讯 SOE 最终响应。
     *
     * @param response 末帧响应
     * @return 统一评测结果
     */
    public static SpeechEvalResult toResult(TransmitOralProcessResponse response) {
        if (response == null) {
            return SpeechEvalResult.failure("SOE_EMPTY_RESPONSE", "腾讯返回空响应");
        }
        if (!STATUS_FINISHED.equalsIgnoreCase(response.getStatus())) {
            return SpeechEvalResult.failure("SOE_NOT_FINISHED", "评测未完成，status=" + response.getStatus());
        }
        WordRsp[] wordResponse = response.getWords();
        if (wordResponse == null || wordResponse.length == 0) {
            return SpeechEvalResult.failure("SOE_EMPTY_RESULT", "评测完成但没有单词结果");
        }
        List<SpeechWord> words = mapWords(wordResponse);
        if (words.isEmpty()) {
            return SpeechEvalResult.failure("SOE_EMPTY_RESULT", "评测完成但没有有效单词结果");
        }
        return SpeechEvalResult.success(totalScore(response), words);
    }

    /**
     * 判定单词问题类型。
     *
     * @param tag      腾讯 MatchTag
     * @param accuracy 腾讯单词准确度
     * @return 问题类型
     */
    public static IssueType issueFor(Long tag, Float accuracy) {
        if (accuracy != null && accuracy < 0) {
            return IssueType.UNKNOWN;
        }
        if (tag == null) {
            return IssueType.NONE;
        }
        return switch (tag.intValue()) {
            case 0 -> IssueType.NONE;
            case 1 -> IssueType.EXTRA;
            case 2 -> IssueType.MISSING;
            case 3 -> IssueType.MISREAD;
            default -> IssueType.UNKNOWN;
        };
    }

    /**
     * 总分：优先 SuggestedScore，否则 PronAccuracy，四舍五入到 0~100。
     *
     * @param response 末帧响应
     * @return 总分；无法判定时为 null
     */
    static Double totalScore(TransmitOralProcessResponse response) {
        Float value = response.getSuggestedScore() != null
                ? response.getSuggestedScore() : response.getPronAccuracy();
        if (value == null || value < 0) {
            return null;
        }
        return (double) Math.round(clamp(value));
    }

    private static List<SpeechWord> mapWords(WordRsp[] wordResponse) {
        List<SpeechWord> words = new ArrayList<>(wordResponse.length);
        for (WordRsp word : wordResponse) {
            if (word == null) {
                continue;
            }
            Float accuracy = word.getPronAccuracy();
            Long tag = word.getMatchTag();
            words.add(new SpeechWord(
                    word.getWord(),
                    word.getReferenceWord(),
                    wordScore(accuracy),
                    tag == null ? null : String.valueOf(tag),
                    issueFor(tag, accuracy)));
        }
        return words;
    }

    private static Double wordScore(Float accuracy) {
        if (accuracy == null || accuracy < 0) {
            return null;
        }
        return (double) clamp(accuracy);
    }

    private static float clamp(float value) {
        return (float) Math.max(MIN_SCORE, Math.min(MAX_SCORE, value));
    }
}