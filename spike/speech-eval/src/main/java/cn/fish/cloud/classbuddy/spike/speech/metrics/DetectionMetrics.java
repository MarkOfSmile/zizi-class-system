package cn.fish.cloud.classbuddy.spike.speech.metrics;

/**
 * 错词检测混淆矩阵 + P/R/F1。
 */
public record DetectionMetrics(
        int tp,
        int fp,
        int fn,
        double precision,
        double recall,
        double f1,
        double falsePositiveRateOnOk) {
}
