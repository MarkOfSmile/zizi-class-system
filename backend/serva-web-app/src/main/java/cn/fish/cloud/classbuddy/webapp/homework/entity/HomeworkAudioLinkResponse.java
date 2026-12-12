package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 作业快照音频直链响应。
 */
@Getter
@Setter
public class HomeworkAudioLinkResponse {

    /** 音频版本：快照对应的原课文音频文件 id，与课本练习共用缓存 */
    private String audioVersion;

    /** 带时效的读取直链 */
    private String url;

    /** 直链过期时间（epoch 毫秒） */
    private Long expiresAt;

    /** 音频字节数，供客户端下载后核对 */
    private Long size;

    /** 音频 Content-Type */
    private String contentType;

    /** 音频时长（毫秒），未知为空 */
    private Integer durationMs;

    /** 原始文件名 */
    private String fileName;
}
