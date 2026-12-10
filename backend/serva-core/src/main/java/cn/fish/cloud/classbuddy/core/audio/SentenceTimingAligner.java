package cn.fish.cloud.classbuddy.core.audio;

import cn.fish.cloud.classbuddy.core.audio.entity.SentenceAlignment;
import cn.fish.cloud.classbuddy.core.audio.entity.SentenceTiming;
import cn.fish.cloud.classbuddy.core.audio.support.WavPcmSupport;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 句子时间轴自动定位：按静音停顿切分，停顿不足时按句子字符占比兜底。
 *
 * <p>算法：20ms 为一帧计算 RMS 能量，以最大能量的 5% 且不低于最小绝对阈值判定有声；
 * 检测长度 ≥180ms 的内部停顿，取最长的 N-1 个停顿中点作为 N 句之间的边界。
 * 停顿不足 N-1 个时，先用字符占比（去掉空白后的长度）计算边界，再用检测到的停顿替换最接近的边界；
 * 最后统一收敛到 0&lt;start&lt;end≤durationMs 且相邻句不重叠。无状态，可复用。</p>
 */
@Component
public class SentenceTimingAligner {

    /** 帧长度（毫秒） */
    private static final int FRAME_MS = 20;

    /** 采样率，与转码器输出一致 */
    private static final int SAMPLE_RATE = 16000;

    /** 每帧字节数：16000Hz * 20ms * 2 字节 */
    private static final int FRAME_BYTES = SAMPLE_RATE * FRAME_MS / 1000 * WavPcmSupport.BYTES_PER_SAMPLE;

    /** 判定停顿的最小长度（毫秒） */
    private static final int MIN_PAUSE_MS = 180;

    /** 有声判定相对阈值：最大帧能量的 5% */
    private static final double RELATIVE_RMS_RATIO = 0.05;

    /** 有声判定最小绝对阈值，防止全静音时把噪声当有声 */
    private static final double MIN_ABS_RMS = 300.0;

    /**
     * 计算每句起止时间。
     *
     * @param pcm           16kHz/16bit/单声道 PCM 字节
     * @param sentenceTexts 句子文本列表（按句序）
     * @return 定位结果；输入不合法或音频过短时返回空结果
     */
    public SentenceAlignment align(byte[] pcm, List<String> sentenceTexts) {
        if (pcm == null || pcm.length < FRAME_BYTES || sentenceTexts == null || sentenceTexts.isEmpty()) {
            return SentenceAlignment.empty();
        }
        int sentenceCount = sentenceTexts.size();
        long durationMs = WavPcmSupport.pcmLengthToMs(pcm.length);
        if (durationMs < sentenceCount) {
            return SentenceAlignment.empty();
        }

        double[] frameRms = frameRms(pcm);
        double maxRms = max(frameRms);
        double threshold = Math.max(maxRms * RELATIVE_RMS_RATIO, MIN_ABS_RMS);
        List<Pause> pauses = detectPauses(frameRms, threshold);

        if (pauses.size() >= sentenceCount - 1) {
            return buildByPauses(durationMs, pauses, sentenceCount);
        }
        return buildMixed(durationMs, sentenceTexts, pauses);
    }

    /**
     * 全部边界由停顿中点确定。
     */
    private SentenceAlignment buildByPauses(long durationMs, List<Pause> pauses, int sentenceCount) {
        List<Pause> selected = pauses.stream()
                .sorted(Comparator.comparingLong(Pause::durationMs).reversed())
                .limit(sentenceCount - 1L)
                .sorted(Comparator.comparingLong(Pause::midMs))
                .toList();
        long[] boundaries = new long[selected.size()];
        for (int i = 0; i < selected.size(); i++) {
            boundaries[i] = selected.get(i).midMs();
        }
        if (!normalize(boundaries, durationMs, sentenceCount)) {
            return SentenceAlignment.empty();
        }
        return toAlignment(boundaries, durationMs, sentenceCount, 0);
    }

    /**
     * 停顿不足：字符占比兜底，检测到的停顿替换最接近的边界。
     */
    private SentenceAlignment buildMixed(long durationMs, List<String> sentenceTexts, List<Pause> pauses) {
        int sentenceCount = sentenceTexts.size();
        long[] boundaries = proportionalBoundaries(durationMs, sentenceTexts);
        boolean[] fromPause = new boolean[boundaries.length];
        for (Pause pause : pauses) {
            int slot = nearestSlot(boundaries, fromPause, pause.midMs());
            if (slot >= 0) {
                boundaries[slot] = pause.midMs();
                fromPause[slot] = true;
            }
        }
        int estimatedCount = 0;
        for (boolean detected : fromPause) {
            if (!detected) {
                estimatedCount++;
            }
        }
        if (!normalize(boundaries, durationMs, sentenceCount)) {
            return SentenceAlignment.empty();
        }
        return toAlignment(boundaries, durationMs, sentenceCount, estimatedCount);
    }

    private long[] proportionalBoundaries(long durationMs, List<String> sentenceTexts) {
        int sentenceCount = sentenceTexts.size();
        int[] weights = new int[sentenceCount];
        int totalWeight = 0;
        for (int i = 0; i < sentenceCount; i++) {
            weights[i] = Math.max(1, strippedLength(sentenceTexts.get(i)));
            totalWeight += weights[i];
        }
        long[] boundaries = new long[sentenceCount - 1];
        long cumulative = 0;
        for (int i = 0; i < boundaries.length; i++) {
            cumulative += weights[i];
            boundaries[i] = durationMs * cumulative / totalWeight;
        }
        return boundaries;
    }

    private static int nearestSlot(long[] boundaries, boolean[] fromPause, long midMs) {
        int best = -1;
        long bestDistance = Long.MAX_VALUE;
        for (int i = 0; i < boundaries.length; i++) {
            if (fromPause[i]) {
                continue;
            }
            long distance = Math.abs(boundaries[i] - midMs);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    /**
     * 收敛边界：严格递增，且为每句保留至少 1ms。
     */
    private static boolean normalize(long[] boundaries, long durationMs, int sentenceCount) {
        long previous = 0;
        for (int i = 0; i < boundaries.length; i++) {
            long min = previous + 1;
            long max = durationMs - (sentenceCount - 1 - i);
            if (min > max) {
                return false;
            }
            long value = Math.max(min, Math.min(boundaries[i], max));
            boundaries[i] = value;
            previous = value;
        }
        return true;
    }

    private static SentenceAlignment toAlignment(long[] boundaries, long durationMs,
                                                 int sentenceCount, int estimatedCount) {
        List<SentenceTiming> timings = new ArrayList<>(sentenceCount);
        long start = 0;
        for (int i = 0; i < sentenceCount; i++) {
            long end = i < boundaries.length ? boundaries[i] : durationMs;
            timings.add(new SentenceTiming((int) start, (int) end));
            start = end;
        }
        return new SentenceAlignment(List.copyOf(timings), estimatedCount);
    }

    /**
     * 逐帧 RMS 能量；不足一帧的尾部忽略。
     */
    private static double[] frameRms(byte[] pcm) {
        int frameCount = pcm.length / FRAME_BYTES;
        int samplesPerFrame = FRAME_BYTES / WavPcmSupport.BYTES_PER_SAMPLE;
        double[] rms = new double[frameCount];
        for (int frame = 0; frame < frameCount; frame++) {
            int offset = frame * FRAME_BYTES;
            double sum = 0;
            for (int sample = 0; sample < samplesPerFrame; sample++) {
                int low = pcm[offset + sample * 2] & 0xFF;
                int high = pcm[offset + sample * 2 + 1];
                int value = (high << 8) | low;
                sum += (double) value * value;
            }
            rms[frame] = Math.sqrt(sum / samplesPerFrame);
        }
        return rms;
    }

    /**
     * 检测内部停顿（忽略开头与结尾静音），返回停顿中点与长度。
     */
    private static List<Pause> detectPauses(double[] frameRms, double threshold) {
        List<Pause> pauses = new ArrayList<>();
        int start = -1;
        for (int frame = 0; frame < frameRms.length; frame++) {
            boolean silent = frameRms[frame] < threshold;
            if (silent && start < 0) {
                start = frame;
            }
            else if (!silent && start >= 0) {
                addPause(pauses, start, frame);
                start = -1;
            }
        }
        return pauses;
    }

    private static void addPause(List<Pause> pauses, int startFrame, int endFrame) {
        if (startFrame == 0) {
            return;
        }
        long durationMs = (long) (endFrame - startFrame) * FRAME_MS;
        if (durationMs < MIN_PAUSE_MS) {
            return;
        }
        long startMs = (long) startFrame * FRAME_MS;
        pauses.add(new Pause(startMs + durationMs / 2, durationMs));
    }

    private static double max(double[] values) {
        double max = 0;
        for (double value : values) {
            max = Math.max(max, value);
        }
        return max;
    }

    private static int strippedLength(String text) {
        if (text == null) {
            return 0;
        }
        return text.replaceAll("\\s+", "").length();
    }

    /**
     * 停顿：中点毫秒与长度毫秒。
     */
    private record Pause(long midMs, long durationMs) {
    }
}