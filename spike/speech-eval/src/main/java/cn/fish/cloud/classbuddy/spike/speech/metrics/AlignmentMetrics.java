package cn.fish.cloud.classbuddy.spike.speech.metrics;

/**
 * 归一化 + LCS 词对齐结果。
 */
public record AlignmentMetrics(
        int matched,
        int referenceTotal,
        int hypothesisTotal,
        double precision,
        double recall,
        double f1) {
}
