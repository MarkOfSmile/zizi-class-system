package cn.fish.cloud.classbuddy.spike.speech.model;

import java.util.List;

/**
 * manifest 中的一条评测样本。
 */
public record ManifestEntry(
        String id,
        String audio,
        String referenceText,
        EvalMode evalMode,
        Double scoreCoeff,
        List<GroundTruthWord> groundTruth,
        String notes) {
}
