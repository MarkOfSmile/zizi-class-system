package cn.fish.cloud.classbuddy.core.file.entity;

/**
 * 签名读取直链。
 *
 * @param url      访问地址：对象存储为绝对地址，本地磁盘为以 {@code /api/v1/storage/} 开头的相对地址
 * @param expiresAt 过期时间（epoch 毫秒）
 */
public record SignedLinkDTO(String url, long expiresAt) {
}
