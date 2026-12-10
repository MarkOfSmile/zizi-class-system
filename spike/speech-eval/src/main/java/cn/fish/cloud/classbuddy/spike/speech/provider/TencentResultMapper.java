package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.IssueType;
import cn.fish.cloud.classbuddy.spike.speech.model.PhoneResult;
import cn.fish.cloud.classbuddy.spike.speech.model.WordResult;
import com.tencentcloudapi.soe.v20180724.models.PhoneInfo;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessResponse;
import com.tencentcloudapi.soe.v20180724.models.WordRsp;

import java.util.ArrayList;
import java.util.List;

/**
 * 腾讯 SOE 响应 -> 统一 EvalResult。
 *
 * <p>只解析 Status=Finished 的最终响应；PronAccuracy=-1 表示完全不匹配，
 * 分数置空并标 UNKNOWN，不能当 0 分。PronFluency/PronCompletion 为 0~1，统一乘 100。</p>
 */
public final class TencentResultMapper {

    private TencentResultMapper() {
    }

    public static EvalResult toResult(String provider, String clipId,
                                      TransmitOralProcessResponse response, long elapsedMs) {
        if (response == null) {
            return EvalResult.failure(provider, clipId, "SOE_EMPTY_RESPONSE", "腾讯返回空响应", elapsedMs);
        }
        if (!"Finished".equalsIgnoreCase(response.getStatus())) {
            return EvalResult.failure(provider, clipId, "SOE_NOT_FINISHED",
                    "评测未完成，status=" + response.getStatus(), elapsedMs);
        }
        WordRsp[] words = response.getWords();
        if (words == null || words.length == 0) {
            return EvalResult.failure(provider, clipId, "SOE_EMPTY_RESULT",
                    "评测完成但没有单词结果", elapsedMs);
        }

        List<WordResult> mapped = new ArrayList<>();
        for (WordRsp word : words) {
            if (word == null) {
                continue;
            }
            Float accuracy = word.getPronAccuracy();
            Long tag = word.getMatchTag();
            List<PhoneResult> phones = mapPhones(word.getPhoneInfos());
            mapped.add(new WordResult(
                    word.getWord(),
                    word.getReferenceWord(),
                    scoreOrNull(accuracy),
                    tag == null ? null : String.valueOf(tag),
                    issueFor(tag, accuracy),
                    toInt(word.getMemBeginTime()),
                    toInt(word.getMemEndTime()),
                    phones));
        }
        if (mapped.isEmpty()) {
            return EvalResult.failure(provider, clipId, "SOE_EMPTY_RESULT",
                    "评测完成但没有有效单词结果", elapsedMs);
        }

        return new EvalResult(
                provider,
                clipId,
                true,
                null,
                null,
                elapsedMs,
                false,
                scoreOrNull(response.getSuggestedScore()),
                scoreOrNull(response.getPronAccuracy()),
                ratioTo100(response.getPronFluency()),
                ratioTo100(response.getPronCompletion()),
                mapped,
                "status=" + response.getStatus() + ",requestId=" + response.getRequestId());
    }

    private static List<PhoneResult> mapPhones(PhoneInfo[] phones) {
        if (phones == null || phones.length == 0) {
            return List.of();
        }
        List<PhoneResult> result = new ArrayList<>(phones.length);
        for (PhoneInfo phone : phones) {
            if (phone == null) {
                continue;
            }
            Float accuracy = phone.getPronAccuracy();
            Long tag = phone.getMatchTag();
            result.add(new PhoneResult(
                    phone.getPhone(),
                    phone.getReferencePhone(),
                    scoreOrNull(accuracy),
                    issueFor(tag, accuracy)));
        }
        return result;
    }

    /** MatchTag: 0 匹配、1 新增、2 缺少、3 错读、4 未录入；PronAccuracy=-1 优先判 UNKNOWN。 */
    static IssueType issueFor(Long tag, Float accuracy) {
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

    static Double scoreOrNull(Float value) {
        if (value == null || value < 0) {
            return null;
        }
        return value.doubleValue();
    }

    static Double ratioTo100(Float value) {
        if (value == null) {
            return null;
        }
        return value.doubleValue() * 100.0;
    }

    private static Integer toInt(Long value) {
        if (value == null) {
            return null;
        }
        if (value > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        if (value < Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return value.intValue();
    }
}
