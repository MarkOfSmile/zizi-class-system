package cn.fish.cloud.classbuddy.core.audio;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.audio.config.AudioProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 音频转码器单元测试：合规 WAV 跳过转码、PCM/时长读取、转码命令缺失错误路径。
 */
class AudioTranscoderTest {

    private static final int DURATION_MS = 500;

    @TempDir
    private Path tempDir;

    @Test
    void shouldReuseCompliantWavWithoutTranscoding() throws IOException {
        Path source = writeWav(tempDir, "demo.wav", 16000, 16, 1);
        AudioTranscoder transcoder = newTranscoder("ffmpeg-not-needed", "afconvert-not-needed");

        Path result = transcoder.toPcmWav(source, "demo.wav", "audio/wav");

        assertEquals(source, result);
    }

    @Test
    void shouldReadPcmAndDuration() throws IOException {
        Path source = writeWav(tempDir, "demo.wav", 16000, 16, 1);
        AudioTranscoder transcoder = newTranscoder("ffmpeg", "afconvert");

        byte[] pcm = transcoder.readPcm(source);

        assertEquals(16000 * 2 * DURATION_MS / 1000, pcm.length);
        assertEquals(DURATION_MS, transcoder.durationMs(source));
    }

    @Test
    void shouldFailWithInstallHintWhenTranscodersUnavailable() throws IOException {
        Path source = tempDir.resolve("record.m4a");
        Files.write(source, new byte[]{1, 2, 3, 4, 5});
        AudioTranscoder transcoder = newTranscoder("ffmpeg-command-not-exists-xyz", "afconvert-command-not-exists-xyz");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> transcoder.toPcmWav(source, "record.m4a", "audio/mp4"));

        assertEquals("15010", exception.getCode());
        assertTrue(exception.getMessage().contains("ffmpeg"), "错误提示应引导安装 ffmpeg");
    }

    @Test
    void shouldFailWhenSourceMissing() {
        AudioTranscoder transcoder = newTranscoder("ffmpeg", "afconvert");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> transcoder.toPcmWav(tempDir.resolve("missing.wav"), "missing.wav", "audio/wav"));

        assertEquals("15010", exception.getCode());
    }

    private AudioTranscoder newTranscoder(String ffmpegCommand, String afconvertCommand) {
        AudioProperties properties = new AudioProperties();
        properties.setFfmpegCommand(ffmpegCommand);
        properties.setAfconvertCommand(afconvertCommand);
        properties.setTempDir(tempDir.resolve("transcode-temp").toString());
        return new AudioTranscoder(properties);
    }

    private static Path writeWav(Path dir, String name, int sampleRate, int bits, int channels) throws IOException {
        int frameCount = sampleRate * DURATION_MS / 1000;
        int bytesPerFrame = channels * bits / 8;
        byte[] data = new byte[frameCount * bytesPerFrame];
        AudioFormat format = new AudioFormat(sampleRate, bits, channels, true, false);
        try (AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(data), format, frameCount)) {
            Path file = dir.resolve(name);
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file.toFile());
            return file;
        }
    }
}