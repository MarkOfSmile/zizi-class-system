package cn.fish.cloud.classbuddy.spike.speech.model;

import java.nio.file.Path;
import java.util.List;

/**
 * 一次评测请求（与厂商无关）。
 *
 * groundTruth 为本地人工标注，仅供 mock provider / 指标计算使用；
 * 真实厂商适配器应忽略该字段。
 */
public record EvalRequest(
        String clipId,
        Path audioPath,
        String referenceText,
        EvalMode mode,
        Double scoreCoeff,
        List<GroundTruthWord> groundTruth) {
}
