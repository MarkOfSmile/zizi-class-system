package cn.fish.cloud.classbuddy.webapp.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 示范音频直链响应：版本、读取地址与元数据。
 */
@Getter
@Setter
public class AudioLinkResponse {

    /** 音频版本：当前音频文件 id，替换音频即变化 */
    private String audioVersion;

    /** 带时效的读取直链：对象存储为绝对地址，本地磁盘为以 /api/v1/storage/ 开头的相对地址 */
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
