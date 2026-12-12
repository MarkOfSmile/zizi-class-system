package cn.fish.cloud.classbuddy.core.file.entity;

/**
 * 上传登记结果。
 *
 * @param uploadToken 上传登记凭证，登记时提交
 * @param url         预签名上传地址：对象存储为绝对地址，本地磁盘为以 {@code /api/v1/storage/} 开头的相对地址
 * @param method      直传方法，固定为 PUT
 * @param expiresAt   凭证与地址的过期时间（epoch 毫秒）
 */
public record UploadGrantDTO(String uploadToken, String url, String method, long expiresAt) {
}
