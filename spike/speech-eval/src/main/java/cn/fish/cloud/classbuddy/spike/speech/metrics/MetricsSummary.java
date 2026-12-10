package cn.fish.cloud.classbuddy.spike.speech.metrics;

/**
 * 汇总指标。
 */
public record MetricsSummary(
        int totalClips,
        int successClips,
        int failureClips,
        int rejectedClips,
        AlignmentMetrics alignment,
        DetectionMetrics detection,
        ScoreSeparation separation,
        LatencyMetrics latency,
        double estimatedCost) {

    /** 小工具：null -> "N/A"。 */
    public static String na(Double v) {
        return v == null ? "N/A" : String.format("%.2f", v);
    }

    public String toMarkdown() {
        StringBuilder sb = new StringBuilder();
        sb.append("## 汇总指标\n\n");
        sb.append("| 指标 | 值 |\n|---|---|\n");
        sb.append("| 样本总数 | ").append(totalClips).append(" |\n");
        sb.append("| 成功 | ").append(successClips).append(" |\n");
        sb.append("| 失败 | ").append(failureClips).append(" |\n");
        sb.append("| rejected | ").append(rejectedClips).append(" |\n");
        sb.append("| 词对齐 precision | ").append(na(alignment.precision())).append(" |\n");
        sb.append("| 词对齐 recall | ").append(na(alignment.recall())).append(" |\n");
        sb.append("| 词对齐 F1 | ").append(na(alignment.f1())).append(" |\n");
        sb.append("| 错词检测 TP/FP/FN | ").append(detection.tp()).append("/").append(detection.fp()).append("/").append(detection.fn()).append(" |\n");
        sb.append("| 错词检测 precision | ").append(na(detection.precision())).append(" |\n");
        sb.append("| 错词检测 recall | ").append(na(detection.recall())).append(" |\n");
        sb.append("| 错词检测 F1 | ").append(na(detection.f1())).append(" |\n");
        sb.append("| OK 词误报率 | ").append(na(detection.falsePositiveRateOnOk())).append(" |\n");
        sb.append("| OK 词得分 均值/中位 | ").append(na(separation.okMean())).append(" / ").append(na(separation.okMedian())).append(" |\n");
        sb.append("| 错词得分 均值/中位 | ").append(na(separation.errorMean())).append(" / ").append(na(separation.errorMedian())).append(" |\n");
        sb.append("| AUC (score separation) | ").append(na(separation.auc())).append(" |\n");
        sb.append("| 延迟 p50/p95 (ms) | ").append(String.format("%.1f", latency.p50Ms())).append(" / ")
          .append(String.format("%.1f", latency.p95Ms())).append(" |\n");
        sb.append("| 估算成本 (costPerCall*1000) | ").append(String.format("%.4f", estimatedCost())).append(" |\n");
        return sb.toString();
    }

    /** 供 Runner 生成 per-clip 摘要行。 */
    public record ClipLine(String clipId, boolean success, Double totalScore,
                           int wordCount, long elapsedMs, String errorCode) {
    }
}
