package cn.fish.cloud.classbuddy.core.audio;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.audio.config.AudioProperties;
import cn.fish.cloud.classbuddy.core.audio.support.WavPcmSupport;
import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 音频转码器：把上传的示范音频/练习录音统一转为 16kHz/16bit/单声道 WAV。
 *
 * <p>已是合规 WAV 时直接复用；否则优先调用 ffmpeg，失败或不可用时在 macOS 回退 afconvert。
 * 两者都不可用时抛 15010，并提示安装 ffmpeg。临时文件写入应用专用临时目录，进程超时 60 秒，
 * 转码输出重定向到日志文件，失败时记录日志尾部便于排查。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AudioTranscoder {

    /** 应用临时子目录名（位于 java.io.tmpdir 下） */
    private static final String APP_TEMP_DIR = "class-system-audio";

    /** 转码进程超时（秒） */
    private static final long PROCESS_TIMEOUT_SECONDS = 60L;

    /** 失败日志保留的字符数 */
    private static final int LOG_TAIL_LENGTH = 2000;

    private final AudioProperties audioProperties;

    /** 本实例创建的临时文件，用于 @PreDestroy 尽力清理 */
    private final Set<Path> tempFiles = ConcurrentHashMap.newKeySet();

    /**
     * 将源音频转为 16kHz/16bit/单声道 WAV。
     *
     * @param source           源文件
     * @param originalFileName 原始文件名，用于判断格式，可为空
     * @param contentType      原始 Content-Type，用于判断格式，可为空
     * @return 合规 WAV 路径；源文件已合规时返回源文件本身
     */
    public Path toPcmWav(Path source, String originalFileName, String contentType) {
        if (source == null || !Files.isRegularFile(source)) {
            throw processFailed("源音频文件不存在");
        }
        if (isWavHint(originalFileName, contentType) && WavPcmSupport.isRequiredWav(source)) {
            return source;
        }
        if (WavPcmSupport.looksLikeWav(source) && WavPcmSupport.isRequiredWav(source)) {
            return source;
        }
        Path output = createTempFile("audio-", ".wav");
        if (runFfmpeg(source, output) && WavPcmSupport.isRequiredWav(output)) {
            return output;
        }
        deleteQuietly(output);
        if (runAfconvert(source, output) && WavPcmSupport.isRequiredWav(output)) {
            return output;
        }
        cleanup(output);
        throw processFailed("未找到可用的音频转码工具，请安装 ffmpeg（macOS 可执行 brew install ffmpeg）后重试");
    }

    /**
     * 计算合规 WAV 的时长。
     *
     * @param wavPath 合规 WAV 路径
     * @return 时长（毫秒）
     */
    public long durationMs(Path wavPath) {
        try {
            return WavPcmSupport.durationMs(wavPath);
        }
        catch (IOException e) {
            throw processFailed("读取音频时长失败：" + e.getMessage());
        }
    }

    /**
     * 读取合规 WAV 的 PCM 数据（16bit 小端、单声道）。
     *
     * @param wavPath 合规 WAV 路径
     * @return PCM 字节
     */
    public byte[] readPcm(Path wavPath) {
        try {
            return WavPcmSupport.readPcm(wavPath);
        }
        catch (IOException e) {
            throw processFailed("读取音频数据失败：" + e.getMessage());
        }
    }

    /**
     * 删除调用方传入的临时文件；只应传入本次上传/转码产生的临时文件。
     *
     * @param path 临时文件路径，可为空
     */
    public void cleanup(Path path) {
        if (path == null) {
            return;
        }
        tempFiles.remove(path);
        try {
            Files.deleteIfExists(path);
        }
        catch (IOException e) {
            log.warn("清理音频临时文件失败，file={}", path, e);
        }
    }

    /**
     * 删除上一次转码尝试留下的输出文件，保留临时文件登记以便后续清理。
     */
    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        }
        catch (IOException e) {
            log.warn("删除音频转码中间文件失败，file={}", path, e);
        }
    }

    /**
     * 应用关闭时尽力清理本实例产生的临时文件。
     */
    @PreDestroy
    public void destroy() {
        for (Path file : new ArrayList<>(tempFiles)) {
            cleanup(file);
        }
    }

    private boolean runFfmpeg(Path source, Path output) {
        List<String> command = List.of(
                audioProperties.getFfmpegCommand(),
                "-y",
                "-i", source.toString(),
                "-ac", "1",
                "-ar", "16000",
                "-acodec", "pcm_s16le",
                output.toString());
        return runCommand(command, "ffmpeg");
    }

    private boolean runAfconvert(Path source, Path output) {
        List<String> command = List.of(
                audioProperties.getAfconvertCommand(),
                "-f", "WAVE",
                "-d", "LEI16@16000",
                "-c", "1",
                source.toString(),
                output.toString());
        return runCommand(command, "afconvert");
    }

    /**
     * 执行转码命令；命令不存在、超时或退出码非 0 均视为失败。
     */
    private boolean runCommand(List<String> command, String toolName) {
        Path logFile = createTempFile("transcode-", ".log");
        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.redirectErrorStream(true);
            builder.redirectOutput(logFile.toFile());
            process = builder.start();
            boolean finished = process.waitFor(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("{} 转码超时（{} 秒）", toolName, PROCESS_TIMEOUT_SECONDS);
                return false;
            }
            int exitCode = process.exitValue();
            if (exitCode != 0) {
                log.warn("{} 转码失败，exitCode={}，输出：{}", toolName, exitCode, readLogTail(logFile));
                return false;
            }
            return true;
        }
        catch (IOException e) {
            log.warn("{} 命令不可用：{}", toolName, e.getMessage());
            return false;
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("{} 转码被中断", toolName);
            return false;
        }
        finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            cleanup(logFile);
        }
    }

    private String readLogTail(Path logFile) {
        try {
            String content = Files.readString(logFile, StandardCharsets.UTF_8);
            if (content.length() <= LOG_TAIL_LENGTH) {
                return content;
            }
            return content.substring(content.length() - LOG_TAIL_LENGTH);
        }
        catch (IOException e) {
            return "(读取转码日志失败)";
        }
    }

    private Path createTempFile(String prefix, String suffix) {
        Path tempDir = resolveTempDir();
        try {
            Files.createDirectories(tempDir);
            Path file = Files.createTempFile(tempDir, prefix, suffix);
            tempFiles.add(file);
            return file;
        }
        catch (IOException e) {
            throw processFailed("创建音频临时文件失败：" + e.getMessage());
        }
    }

    private Path resolveTempDir() {
        String configured = audioProperties.getTempDir();
        if (configured != null && !configured.isBlank()) {
            return Paths.get(configured.trim());
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), APP_TEMP_DIR);
    }

    private static boolean isWavHint(String fileName, String contentType) {
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).contains("wav")) {
            return true;
        }
        if (fileName == null) {
            return false;
        }
        return fileName.toLowerCase(Locale.ROOT).endsWith(".wav");
    }

    private static BusinessException processFailed(String detail) {
        return new BusinessException(TextbookErrorCode.AUDIO_PROCESS_FAILED.getCode(),
                TextbookErrorCode.AUDIO_PROCESS_FAILED.getMessage() + "：" + detail);
    }
}