package cn.fish.cloud.classbuddy.core.lesson.entity;

/**
 * 音频读取直链业务对象。
 *
 * @param audioVersion 音频版本：课文当前音频文件 id；替换音频即变化
 * @param url          带时效的读取直链：对象存储为绝对地址，本地磁盘为以 {@code /api/v1/storage/} 开头的相对地址
 * @param expiresAt    直链过期时间（epoch 毫秒）
 * @param size         音频字节数，供客户端下载后核对
 * @param contentType  音频 Content-Type
 * @param durationMs   音频时长（毫秒），未知为空
 * @param fileName     原始文件名
 */
public record AudioLinkDTO(String audioVersion, String url, long expiresAt, long size, String contentType,
                           Integer durationMs, String fileName) {
}
