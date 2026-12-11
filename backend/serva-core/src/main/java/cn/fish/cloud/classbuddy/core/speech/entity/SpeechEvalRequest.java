package cn.fish.cloud.classbuddy.core.speech.entity;

import java.nio.file.Path;

/**
 * 语音评测请求。
 *
 * @param referenceText 参考文本（句子）
 * @param audioPath     16kHz/16bit/单声道 WAV 临时文件
 * @param scoreCoeff    腾讯 SOE 评分宽松系数，可空（空时使用配置默认值）
 * @param purpose       评测用途；旧调用默认按个人跟读处理
 * @param durationMs    录音时长（毫秒），作业 mock 用于确定全对/有错
 */
public record SpeechEvalRequest(
        String referenceText,
        Path audioPath,
        Double scoreCoeff,
        SpeechPurpose purpose,
        Long durationMs) {

    /**
     * 兼容旧调用的构造：个人跟读用途、时长未知。
     *
     * @param referenceText 参考文本
     * @param audioPath     音频路径
     * @param scoreCoeff    评分系数
     */
    public SpeechEvalRequest(String referenceText, Path audioPath, Double scoreCoeff) {
        this(referenceText, audioPath, scoreCoeff, SpeechPurpose.SENTENCE, null);
    }

    public SpeechEvalRequest {
        if (purpose == null) {
            purpose = SpeechPurpose.SENTENCE;
        }
    }
}
