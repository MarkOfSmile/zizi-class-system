package cn.fish.cloud.classbuddy.spike.speech.model;

import java.util.List;

/**
 * 一次评测的完整结果（与厂商无关）。
 */
public record EvalResult(
        String provider,
        String clipId,
        boolean success,
        String errorCode,
        String errorMessage,
        long elapsedMs,
        boolean rejected,
        Double totalScore,
        Double accuracyScore,
        Double fluencyScore,
        Double integrityScore,
        List<WordResult> words,
        String rawResponse) {

    /** 失败结果工厂：words 为空列表，scores 为 null。 */
    public static EvalResult failure(String provider, String clipId, String errorCode,
                                     String errorMessage, long elapsedMs) {
        return new EvalResult(provider, clipId, false, errorCode, errorMessage,
                elapsedMs, false, null, null, null, null, List.of(), null);
    }
}
