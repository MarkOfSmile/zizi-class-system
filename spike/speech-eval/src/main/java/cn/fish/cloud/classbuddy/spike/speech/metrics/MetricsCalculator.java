package cn.fish.cloud.classbuddy.spike.speech.metrics;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.GroundTruthWord;
import cn.fish.cloud.classbuddy.spike.speech.model.ManifestEntry;
import cn.fish.cloud.classbuddy.spike.speech.model.WordResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 指标计算：词对齐 / 错词检测 / 得分分离 / 延迟 / 成本。
 */
public class MetricsCalculator {

    private final double detectionThreshold;

    public MetricsCalculator(double detectionThreshold) {
        this.detectionThreshold = detectionThreshold;
    }

    public MetricsSummary calculate(List<EvalResult> results,
                                    Map<String, ManifestEntry> manifestById,
                                    double costPerCall) {
        int success = 0, failure = 0, rejected = 0;
        List<Long> latencies = new ArrayList<>();

        // 对齐：累加到宏平均
        long alignMatched = 0, alignRef = 0, alignHyp = 0;

        // 错词检测混淆矩阵
        int tp = 0, fp = 0, fn = 0;
        int okFlagged = 0, okTotal = 0;

        List<Double> okScores = new ArrayList<>();
        List<Double> errorScores = new ArrayList<>();

        for (EvalResult r : results) {
            if (r.rejected()) {
                rejected++;
            }
            if (!r.success()) {
                failure++;
                continue;
            }
            success++;
            latencies.add(r.elapsedMs());

            ManifestEntry entry = manifestById.get(r.clipId());
            if (entry == null) {
                continue;
            }

            // ---- 词对齐：referenceText vs provider words ----
            List<String> ref = normalizeWords(entry.referenceText());
            List<String> hyp = new ArrayList<>();
            if (r.words() != null) {
                for (WordResult w : r.words()) {
                    if (w != null && w.word() != null) {
                        hyp.add(normalize(w.word()));
                    }
                }
            }
            int lcs = lcsLength(ref, hyp);
            alignMatched += lcs;
            alignRef += ref.size();
            alignHyp += hyp.size();

            // ---- 错词检测 ----
            // ground truth 错词（type != OK）
            Set<String> truthErrorWords = new HashSet<>();
            Set<String> truthOkWords = new HashSet<>();
            for (GroundTruthWord gt : entry.groundTruth()) {
                String n = normalize(gt.word());
                if (n.isEmpty()) {
                    continue;
                }
                if (gt.isError()) {
                    truthErrorWords.add(n);
                } else {
                    truthOkWords.add(n);
                }
            }

            // provider 标记为错的词：issueType != NONE 或 score < threshold
            Set<String> providerErrorWords = new HashSet<>();
            if (r.words() != null) {
                for (WordResult w : r.words()) {
                    if (w == null || w.word() == null) {
                        continue;
                    }
                    boolean flagged = (w.issueType() != null && w.issueType() != cn.fish.cloud.classbuddy.spike.speech.model.IssueType.NONE)
                            || (w.score() != null && w.score() < detectionThreshold);
                    String n = normalize(w.word());
                    if (!n.isEmpty() && flagged) {
                        providerErrorWords.add(n);
                    }
                    // score separation（只统计有 score 的）
                    if (w.score() != null) {
                        if (truthErrorWords.contains(n)) {
                            errorScores.add(w.score());
                        } else if (truthOkWords.contains(n)) {
                            okScores.add(w.score());
                            okTotal++;
                            if (flagged) {
                                okFlagged++;
                            }
                        }
                    }
                }
            }

            for (String n : union(truthErrorWords, providerErrorWords)) {
                boolean inTruth = truthErrorWords.contains(n);
                boolean inProvider = providerErrorWords.contains(n);
                if (inTruth && inProvider) {
                    tp++;
                } else if (inProvider) {
                    fp++;
                } else {
                    fn++;
                }
            }
        }

        AlignmentMetrics alignment = buildAlignment(alignMatched, alignRef, alignHyp);
        DetectionMetrics detection = buildDetection(tp, fp, fn, okTotal, okFlagged);
        ScoreSeparation separation = buildSeparation(okScores, errorScores);
        LatencyMetrics latency = buildLatency(latencies);
        double cost = costPerCall * 1000.0;

        return new MetricsSummary(results.size(), success, failure, rejected,
                alignment, detection, separation, latency, cost);
    }

    // ---------- 对齐 ----------

    private AlignmentMetrics buildAlignment(long matched, long refTotal, long hypTotal) {
        if (refTotal == 0 && hypTotal == 0) {
            return new AlignmentMetrics(0, 0, 0, 0.0, 0.0, 0.0);
        }
        double precision = hypTotal == 0 ? 0.0 : (double) matched / hypTotal;
        double recall = refTotal == 0 ? 0.0 : (double) matched / refTotal;
        double f1 = (precision + recall) == 0 ? 0.0 : 2 * precision * recall / (precision + recall);
        return new AlignmentMetrics((int) matched, (int) refTotal, (int) hypTotal, precision, recall, f1);
    }

    /** LCS 长度（动态规划）。 */
    public static int lcsLength(List<String> a, List<String> b) {
        int[][] dp = new int[a.size() + 1][b.size() + 1];
        for (int i = 1; i <= a.size(); i++) {
            for (int j = 1; j <= b.size(); j++) {
                if (a.get(i - 1).equals(b.get(j - 1))) {
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                } else {
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                }
            }
        }
        return dp[a.size()][b.size()];
    }

    /** 小写、去标点，保留字母数字和撇号。 */
    public static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9'\\p{L}\\p{N}]", "");
    }

    /** 按空白分词并归一化。 */
    public static List<String> normalizeWords(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String t : text.trim().split("\\s+")) {
            String n = normalize(t);
            if (!n.isEmpty()) {
                out.add(n);
            }
        }
        return out;
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> u = new HashSet<>(a);
        u.addAll(b);
        return u;
    }

    // ---------- 错词检测 ----------

    private DetectionMetrics buildDetection(int tp, int fp, int fn, int okTotal, int okFlagged) {
        double precision = (tp + fp) == 0 ? 0.0 : (double) tp / (tp + fp);
        double recall = (tp + fn) == 0 ? 0.0 : (double) tp / (tp + fn);
        double f1 = (precision + recall) == 0 ? 0.0 : 2 * precision * recall / (precision + recall);
        double fpr = okTotal == 0 ? 0.0 : (double) okFlagged / okTotal;
        return new DetectionMetrics(tp, fp, fn, precision, recall, f1, fpr);
    }

    // ---------- 得分分离 ----------

    private ScoreSeparation buildSeparation(List<Double> okScores, List<Double> errorScores) {
        Double okMean = okScores.isEmpty() ? null : mean(okScores);
        Double okMedian = okScores.isEmpty() ? null : median(okScores);
        Double errMean = errorScores.isEmpty() ? null : mean(errorScores);
        Double errMedian = errorScores.isEmpty() ? null : median(errorScores);
        Double auc = null;
        if (!okScores.isEmpty() && !errorScores.isEmpty()) {
            double greater = 0, equal = 0;
            for (double ok : okScores) {
                for (double err : errorScores) {
                    if (ok > err) {
                        greater++;
                    } else if (ok == err) {
                        equal++;
                    }
                }
            }
            long total = (long) okScores.size() * errorScores.size();
            auc = (greater + 0.5 * equal) / total;
        }
        return new ScoreSeparation(okMean, okMedian, errMean, errMedian, auc);
    }

    private static double mean(List<Double> values) {
        double sum = 0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    public static double median(List<Double> values) {
        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int n = sorted.size();
        if (n % 2 == 1) {
            return sorted.get(n / 2);
        }
        return (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    // ---------- 延迟（nearest-rank） ----------

    private LatencyMetrics buildLatency(List<Long> latencies) {
        if (latencies.isEmpty()) {
            return new LatencyMetrics(0.0, 0.0);
        }
        List<Long> sorted = new ArrayList<>(latencies);
        Collections.sort(sorted);
        return new LatencyMetrics(nearestRank(sorted, 0.50), nearestRank(sorted, 0.95));
    }

    private static double nearestRank(List<Long> sorted, double percentile) {
        int n = sorted.size();
        int rank = (int) Math.ceil(percentile * n);
        if (rank < 1) {
            rank = 1;
        }
        if (rank > n) {
            rank = n;
        }
        return sorted.get(rank - 1);
    }
}
