package cn.fish.cloud.classbuddy.spike.speech.metrics;

/**
 * 得分分离度：OK 词 vs 错词的 provider score 分布 + AUC。
 * AUC = P(OK > error) + 0.5 * P(equal)；某一侧为空时 auc 为 null (N/A)。
 */
public record ScoreSeparation(
        Double okMean,
        Double okMedian,
        Double errorMean,
        Double errorMedian,
        Double auc) {
}
