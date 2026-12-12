package cn.fish.cloud.classbuddy.core.file.entity;

/**
 * 上传登记凭证中绑定的信息。
 *
 * @param fileId      文件 id
 * @param fileName    原始文件名
 * @param contentType 内容类型
 * @param size        文件大小（字节）
 * @param issuer      签发人用户 id
 */
public record UploadRegistrationDTO(String fileId, String fileName, String contentType, long size, Long issuer) {
}
