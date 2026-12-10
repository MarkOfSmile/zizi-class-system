package cn.fish.cloud.classbuddy.core.speech.entity;

import java.nio.file.Path;

/**
 * 语音评测请求。
 *
 * @param referenceText 参考文本（句子）
 * @param audioPath     16kHz/16bit/单声道 WAV 临时文件
 * @param scoreCoeff    腾讯 SOE 评分宽松系数，可空（空时使用配置默认值）
 */
public record SpeechEvalRequest(
        String referenceText,
        Path audioPath,
        Double scoreCoeff) {
}