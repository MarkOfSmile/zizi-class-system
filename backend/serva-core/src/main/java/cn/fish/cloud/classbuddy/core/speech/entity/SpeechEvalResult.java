package cn.fish.cloud.classbuddy.core.speech.entity;

import java.util.List;

/**
 * 语音评测结果（与厂商无关）。
 *
 * @param success      评测是否成功完成
 * @param rejected     是否拒绝评分（如静音、无法识别）
 * @param errorCode    失败时的厂商内部错误码
 * @param errorMessage 失败时的错误说明
 * @param score        总分 0~100；无法判定时为 null
 * @param words        单词级结果
 */
public record SpeechEvalResult(
        boolean success,
        boolean rejected,
        String errorCode,
        String errorMessage,
        Double score,
        List<SpeechWord> words) {

    public SpeechEvalResult {
        words = words == null ? List.of() : List.copyOf(words);
    }

    /**
     * 成功结果。
     *
     * @param score 总分
     * @param words 单词级结果
     * @return 成功结果
     */
    public static SpeechEvalResult success(Double score, List<SpeechWord> words) {
        return new SpeechEvalResult(true, false, null, null, score, words);
    }

    /**
     * 失败结果，由上层转换为 18002。
     *
     * @param errorCode    厂商内部错误码
     * @param errorMessage 错误说明
     * @return 失败结果
     */
    public static SpeechEvalResult failure(String errorCode, String errorMessage) {
        return new SpeechEvalResult(false, false, errorCode, errorMessage, null, List.of());
    }

    /**
     * 拒绝评分结果（服务可用但音频无法评分），由上层转换为 18003。
     *
     * @param errorCode    厂商内部错误码
     * @param errorMessage 错误说明
     * @return 拒绝结果
     */
    public static SpeechEvalResult rejected(String errorCode, String errorMessage) {
        return new SpeechEvalResult(false, true, errorCode, errorMessage, null, List.of());
    }
}