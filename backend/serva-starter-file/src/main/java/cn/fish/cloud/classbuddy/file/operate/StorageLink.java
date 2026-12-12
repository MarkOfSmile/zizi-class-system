package cn.fish.cloud.classbuddy.file.operate;

/**
 * 签名端点令牌解析出的直链信息。
 *
 * @param operation   操作：写入临时区或读取正式区
 * @param fileId      文件 id
 * @param maxSize     写入时的登记大小（字节），读取时为 0
 * @param contentType 读取时应返回的内容类型，写入时为空
 */
public record StorageLink(Operation operation, String fileId, long maxSize, String contentType) {

    /**
     * 直链允许的操作。
     */
    public enum Operation {

        /** 以 PUT 写入临时区 */
        UPLOAD,

        /** 以 GET 读取正式区 */
        DOWNLOAD
    }
}
