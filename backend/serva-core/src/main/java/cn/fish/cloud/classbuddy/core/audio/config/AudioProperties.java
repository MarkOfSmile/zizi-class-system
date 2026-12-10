package cn.fish.cloud.classbuddy.core.audio.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 音频转码配置。
 *
 * <p>转码器按 ffmpeg → afconvert 顺序探测；命令名可配置为绝对路径或 PATH 中的可执行名。
 * {@code tempDir} 留空时使用 {@code java.io.tmpdir} 下的应用专用目录。</p>
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "serva.audio")
public class AudioProperties {

    /** ffmpeg 命令，默认 ffmpeg */
    private String ffmpegCommand = "ffmpeg";

    /** macOS afconvert 命令，默认 afconvert */
    private String afconvertCommand = "afconvert";

    /** 临时文件目录，可选；留空使用 java.io.tmpdir 下应用专用目录 */
    private String tempDir;
}