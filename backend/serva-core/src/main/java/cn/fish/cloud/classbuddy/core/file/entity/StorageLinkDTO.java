package cn.fish.cloud.classbuddy.core.file.entity;

import cn.fish.cloud.classbuddy.file.operate.StorageLink;

/**
 * 签名端点令牌解析出的直链信息（仅本地磁盘模式）。
 *
 * @param operation   操作：写入临时区或读取正式区
 * @param fileId      文件 id
 * @param maxSize     写入时的登记大小（字节），读取时为 0
 * @param contentType 读取时应返回的内容类型，写入时为空
 */
public record StorageLinkDTO(StorageLink.Operation operation, String fileId, long maxSize, String contentType) {
}
