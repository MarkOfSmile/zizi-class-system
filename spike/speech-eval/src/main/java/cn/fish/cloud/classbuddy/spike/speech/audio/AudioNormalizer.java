package cn.fish.cloud.classbuddy.spike.speech.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * WAV(PCM) 读取与格式校验：必须 16kHz / 16bit / 单声道。
 * 格式不符时抛出带提示的异常（提示先跑 scripts/normalize_audio.sh）。
 */
public class AudioNormalizer {

    public static final float REQUIRED_SAMPLE_RATE = 16000f;
    public static final int REQUIRED_SAMPLE_SIZE_BITS = 16;
    public static final int REQUIRED_CHANNELS = 1;

    /** 校验 WAV 格式是否为 16k/16bit/mono PCM；不符抛 IllegalArgumentException。 */
    public void checkFormat(Path wavPath) throws IOException {
        AudioFormat format = readFormat(wavPath);
        requireFormat(format, wavPath.toString());
    }

    /** 读取 WAV 的 PCM 字节（仅数据部分）。 */
    public byte[] readPcm(Path wavPath) throws IOException {
        AudioFormat format = readFormat(wavPath);
        requireFormat(format, wavPath.toString());
        try (AudioInputStream raw = AudioSystem.getAudioInputStream(wavPath.toFile());
             AudioInputStream pcm = AudioSystem.getAudioInputStream(raw.getFormat(), raw)) {
            return pcm.readAllBytes();
        } catch (UnsupportedAudioFileException e) {
            throw new IOException("不支持的音频文件: " + wavPath + "，请先运行 scripts/normalize_audio.sh", e);
        }
    }

    private AudioFormat readFormat(Path wavPath) throws IOException {
        if (!Files.exists(wavPath)) {
            throw new IOException("音频文件不存在: " + wavPath);
        }
        try {
            return AudioSystem.getAudioFileFormat(wavPath.toFile()).getFormat();
        } catch (UnsupportedAudioFileException e) {
            throw new IllegalArgumentException(
                    "无法解析音频文件 " + wavPath
                            + "（可能不是标准 PCM WAV 或文件不存在）。"
                            + "请先运行 scripts/normalize_audio.sh 或 scripts/extract_audio.sh 转为 16kHz/16bit/单声道 WAV。",
                    e);
        }
    }

    private static void requireFormat(AudioFormat format, String file) {
        boolean ok = Math.abs(format.getSampleRate() - REQUIRED_SAMPLE_RATE) < 0.01f
                && format.getSampleSizeInBits() == REQUIRED_SAMPLE_SIZE_BITS
                && format.getChannels() == REQUIRED_CHANNELS
                && format.getEncoding() == AudioFormat.Encoding.PCM_SIGNED;
        if (!ok) {
            throw new IllegalArgumentException(
                    "音频格式不符: " + file
                            + " (实际: " + format.getSampleRate() + "Hz/"
                            + format.getSampleSizeInBits() + "bit/"
                            + format.getChannels() + "ch " + format.getEncoding() + ")"
                            + "，要求 16000Hz/16bit/1ch PCM_SIGNED。"
                            + "请先运行 spike/speech-eval/scripts/normalize_audio.sh 转换。");
        }
    }
}
