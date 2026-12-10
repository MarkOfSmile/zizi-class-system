package cn.fish.cloud.classbuddy.core.audio;

import cn.fish.cloud.classbuddy.core.audio.entity.SentenceAlignment;
import cn.fish.cloud.classbuddy.core.audio.entity.SentenceTiming;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 句子时间轴自动定位单元测试：合成已知停顿位置的 PCM 验证边界误差与字符占比兜底。
 */
class SentenceTimingAlignerTest {

    private static final int SAMPLE_RATE = 16000;

    private static final int BYTES_PER_SAMPLE = 2;

    private static final double TONE_AMPLITUDE = 12000.0;

    private final SentenceTimingAligner aligner = new SentenceTimingAligner();

    @Test
    void shouldAlignByPausesWithinTolerance() throws IOException {
        // 400ms 有声 + 300ms 静音 + 500ms 有声 + 400ms 静音 + 300ms 有声
        // 停顿中点分别为 550ms、1400ms
        byte[] pcm = concat(tone(400), silence(300), tone(500), silence(400), tone(300));

        SentenceAlignment alignment = aligner.align(pcm, List.of("Hello there.", "How are you?", "Fine."));

        assertEquals(3, alignment.timings().size());
        assertEquals(0, alignment.estimatedCount());
        assertBoundary(550, alignment.timings().get(0).endMs());
        assertBoundary(1400, alignment.timings().get(1).endMs());
        assertEquals(0, alignment.timings().get(0).startMs());
        assertEquals(1900, alignment.timings().get(2).endMs());
        assertContinuous(alignment);
    }

    @Test
    void shouldFallbackToCharacterProportionWhenPausesInsufficient() throws IOException {
        // 仅一个内部停顿（中点 550ms），3 句需要 2 个边界；第 2 个边界按字符占比兜底
        byte[] pcm = concat(tone(400), silence(300), tone(400), tone(400));

        SentenceAlignment alignment = aligner.align(pcm, List.of("aaa", "bb", "cccc"));

        assertEquals(3, alignment.timings().size());
        assertEquals(1, alignment.estimatedCount());
        assertBoundary(550, alignment.timings().get(0).endMs());
        // 1500ms * (3+2)/9 = 833ms
        assertBoundary(833, alignment.timings().get(1).endMs());
        assertContinuous(alignment);
    }

    @Test
    void shouldUseProportionForAllBoundariesWhenNoPauseDetected() throws IOException {
        // 连续有声，无任何停顿：2 个边界全部按字符占比
        byte[] pcm = tone(1200);

        SentenceAlignment alignment = aligner.align(pcm, List.of("aa", "bbbb", "cc"));

        assertEquals(3, alignment.timings().size());
        assertEquals(2, alignment.estimatedCount());
        assertBoundary(300, alignment.timings().get(0).endMs());
        assertBoundary(900, alignment.timings().get(1).endMs());
        assertContinuous(alignment);
    }

    @Test
    void shouldReturnSingleSentenceCoveringWholeAudio() throws IOException {
        byte[] pcm = concat(tone(300), silence(300), tone(300));

        SentenceAlignment alignment = aligner.align(pcm, List.of("Only one sentence."));

        assertEquals(1, alignment.timings().size());
        assertEquals(0, alignment.timings().get(0).startMs());
        assertEquals(900, alignment.timings().get(0).endMs());
    }

    @Test
    void shouldReturnEmptyForInvalidInput() {
        assertTrue(aligner.align(null, List.of("a")).timings().isEmpty());
        assertTrue(aligner.align(new byte[0], List.of("a")).timings().isEmpty());
        assertTrue(aligner.align(tone(100), List.of()).timings().isEmpty());
        assertTrue(aligner.align(silence(1000), null).timings().isEmpty());
    }

    private static void assertBoundary(long expected, int actual) {
        assertTrue(Math.abs(actual - expected) <= 150,
                "边界误差超过 150ms，expected=" + expected + "，actual=" + actual);
    }

    private static void assertContinuous(SentenceAlignment alignment) {
        List<SentenceTiming> timings = alignment.timings();
        for (int i = 0; i < timings.size(); i++) {
            SentenceTiming timing = timings.get(i);
            assertTrue(timing.startMs() >= 0, "起始时间不能为负");
            assertTrue(timing.startMs() < timing.endMs(), "必须满足 start<end");
            if (i > 0) {
                assertEquals(timings.get(i - 1).endMs(), timing.startMs(), "相邻句必须首尾相接且不重叠");
            }
        }
    }

    private static byte[] tone(int durationMs) {
        int samples = durationMs * SAMPLE_RATE / 1000;
        byte[] data = new byte[samples * BYTES_PER_SAMPLE];
        for (int i = 0; i < samples; i++) {
            double value = Math.sin(2 * Math.PI * 440 * i / SAMPLE_RATE) * TONE_AMPLITUDE;
            int sample = (int) Math.round(value);
            data[i * 2] = (byte) (sample & 0xFF);
            data[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
        }
        return data;
    }

    private static byte[] silence(int durationMs) {
        return new byte[durationMs * SAMPLE_RATE / 1000 * BYTES_PER_SAMPLE];
    }

    private static byte[] concat(byte[]... parts) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        for (byte[] part : parts) {
            output.write(part);
        }
        return output.toByteArray();
    }
}