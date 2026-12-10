package cn.fish.cloud.classbuddy.core.audio.support;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 16kHz/16bit/单声道 PCM WAV 读取与格式校验工具。
 *
 * <p>转码器与评测提供方共用：评测厂商统一要求 16000Hz、16bit、单声道、PCM_SIGNED 的 WAV。</p>
 */
public final class WavPcmSupport {

    /** 要求采样率 */
    public static final float REQUIRED_SAMPLE_RATE = 16000f;

    /** 要求位深 */
    public static final int REQUIRED_SAMPLE_SIZE_BITS = 16;

    /** 要求声道数 */
    public static final int REQUIRED_CHANNELS = 1;

    /** 单个采样字节数（16bit） */
    public static final int BYTES_PER_SAMPLE = 2;

    /** 16k/16bit/单声道每秒字节数 */
    public static final int BYTES_PER_SECOND = (int) REQUIRED_SAMPLE_RATE * BYTES_PER_SAMPLE;

    private static final byte[] RIFF_HEADER = {'R', 'I', 'F', 'F'};

    private WavPcmSupport() {
    }

    /**
     * 判断文件是否为要求的 16kHz/16bit/单声道 PCM_SIGNED WAV。
     *
     * @param path 文件路径
     * @return 符合要求返回 true；文件不存在或解析失败返回 false
     */
    public static boolean isRequiredWav(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return false;
        }
        try {
            AudioFormat format = AudioSystem.getAudioFileFormat(path.toFile()).getFormat();
            return isRequiredFormat(format);
        }
        catch (IOException | UnsupportedAudioFileException | RuntimeException e) {
            return false;
        }
    }

    /**
     * 判断文件头是否以 RIFF 开头（快速判断可能是 WAV 容器）。
     *
     * @param path 文件路径
     * @return 是 RIFF 容器返回 true
     */
    public static boolean looksLikeWav(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return false;
        }
        try (var input = Files.newInputStream(path)) {
            byte[] header = input.readNBytes(RIFF_HEADER.length);
            if (header.length < RIFF_HEADER.length) {
                return false;
            }
            for (int i = 0; i < RIFF_HEADER.length; i++) {
                if (header[i] != RIFF_HEADER[i]) {
                    return false;
                }
            }
            return true;
        }
        catch (IOException e) {
            return false;
        }
    }

    /**
     * 读取 WAV 的 PCM 数据（仅声音数据部分，16bit 小端）。
     *
     * @param path WAV 文件路径
     * @return PCM 字节
     * @throws IOException 文件不存在、格式不符或读取失败
     */
    public static byte[] readPcm(Path path) throws IOException {
        AudioFormat format = readFormat(path);
        requireRequiredFormat(format, path);
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(path.toFile())) {
            return stream.readAllBytes();
        }
        catch (UnsupportedAudioFileException e) {
            throw new IOException("不支持的音频文件: " + path, e);
        }
    }

    /**
     * 计算 WAV 时长。
     *
     * @param path WAV 文件路径
     * @return 时长（毫秒）
     * @throws IOException 文件不存在、格式不符或读取失败
     */
    public static long durationMs(Path path) throws IOException {
        AudioFormat format = readFormat(path);
        requireRequiredFormat(format, path);
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(path.toFile())) {
            long frames = stream.getFrameLength();
            if (frames > 0 && format.getFrameRate() > 0) {
                return Math.round(frames * 1000.0 / format.getFrameRate());
            }
        }
        catch (UnsupportedAudioFileException e) {
            throw new IOException("不支持的音频文件: " + path, e);
        }
        return (long) readPcm(path).length * 1000L / BYTES_PER_SECOND;
    }

    /**
     * 计算 PCM 字节对应的毫秒数。
     *
     * @param pcmLength PCM 字节数
     * @return 时长（毫秒）
     */
    public static long pcmLengthToMs(long pcmLength) {
        return pcmLength * 1000L / BYTES_PER_SECOND;
    }

    private static AudioFormat readFormat(Path path) throws IOException {
        if (path == null || !Files.isRegularFile(path)) {
            throw new IOException("音频文件不存在: " + path);
        }
        try {
            return AudioSystem.getAudioFileFormat(path.toFile()).getFormat();
        }
        catch (UnsupportedAudioFileException | RuntimeException e) {
            throw new IOException("无法解析音频文件: " + path, e);
        }
    }

    private static boolean isRequiredFormat(AudioFormat format) {
        if (format == null) {
            return false;
        }
        return Math.abs(format.getSampleRate() - REQUIRED_SAMPLE_RATE) < 0.01f
                && format.getSampleSizeInBits() == REQUIRED_SAMPLE_SIZE_BITS
                && format.getChannels() == REQUIRED_CHANNELS
                && AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding());
    }

    private static void requireRequiredFormat(AudioFormat format, Path path) throws IOException {
        if (!isRequiredFormat(format)) {
            throw new IOException("音频格式不符，要求 16000Hz/16bit/1ch PCM_SIGNED: " + path);
        }
    }
}