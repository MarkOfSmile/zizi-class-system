package cn.fish.cloud.classbuddy.spike.speech.metrics;

/**
 * 延迟分位数（nearest-rank）。单位 ms。
 */
public record LatencyMetrics(
        double p50Ms,
        double p95Ms) {
}
