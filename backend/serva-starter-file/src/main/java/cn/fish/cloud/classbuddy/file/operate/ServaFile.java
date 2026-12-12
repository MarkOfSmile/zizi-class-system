package cn.fish.cloud.classbuddy.file.operate;

import java.io.IOException;
import java.io.InputStream;

/**
 * 文件存储统一入口：本地磁盘与对象存储共用同一套与存储无关的能力。
 *
 * <p>直传分三步：{@link #presignUpload} 签发上传地址，客户端把内容写入临时区，
 * 登记时用 {@link #pendingSize} 核对大小，再用 {@link #promote} 转正。
 * 读取经 {@link #presignDownload} 签发带时效的直链，由客户端直接向存储读取。</p>
 */
public interface ServaFile {

    /**
     * 分配新的文件 id；此时存储中尚无对应对象。
     *
     * @return 文件 id
     */
    String allocateFileId();

    /**
     * 服务端写入：按指定文件 id 把文件流保存到正式区，供存量迁移等场景使用。
     *
     * @param inputStream 文件流
     * @param fileId      文件 id
     * @param size        内容字节数
     */
    void upload(InputStream inputStream, String fileId, long size);

    /**
     * 服务端复制正式区对象，文件 id 重新分配。
     *
     * @param fileId 源文件 id
     * @return 副本文件 id
     */
    String copy(String fileId);

    /**
     * 删除文件；正式区与临时区中同一文件 id 的对象一并删除，不存在时静默。
     *
     * @param fileId 文件 id 列表
     */
    void delete(String... fileId);

    /**
     * 判断正式区对象是否存在。
     *
     * @param fileId 文件 id
     * @return 存在返回 true
     */
    boolean exists(String fileId);

    /**
     * 正式区对象字节数。
     *
     * @param fileId 文件 id
     * @return 字节数
     * @throws IOException 对象不存在或读取失败
     */
    long size(String fileId) throws IOException;

    /**
     * 打开正式区对象的读取流；调用方负责关闭。
     *
     * @param fileId 文件 id
     * @return 输入流
     * @throws IOException 对象不存在或读取失败
     */
    InputStream getInputStream(String fileId) throws IOException;

    /**
     * 签发预签名上传地址：客户端以 PUT 把不超过 maxSize 字节的内容写入临时区。
     *
     * @param fileId      文件 id
     * @param maxSize     登记的文件大小（字节）
     * @param contentType 登记的内容类型；实现可把它绑定进签名
     * @return 上传地址与过期时间
     */
    PresignedLink presignUpload(String fileId, long maxSize, String contentType);

    /**
     * 签发带时效的读取直链。
     *
     * @param fileId      文件 id
     * @param contentType 读取时应返回的内容类型
     * @return 读取地址与过期时间
     */
    PresignedLink presignDownload(String fileId, String contentType);

    /**
     * 临时区对象字节数。
     *
     * @param fileId 文件 id
     * @return 字节数；对象不存在返回 -1
     */
    long pendingSize(String fileId);

    /**
     * 转正：把临时区对象复制到正式区并删除临时区对象，文件 id 不变。
     *
     * @param fileId 文件 id
     */
    void promote(String fileId);

    /**
     * 解析签名端点令牌；只有本地磁盘实现支持。
     *
     * @param token 签名端点令牌
     * @return 直链信息
     */
    StorageLink parseLink(String token);

    /**
     * 按签名端点令牌把内容写入临时区；只有本地磁盘实现支持。
     *
     * @param link        直链信息
     * @param inputStream 请求体
     * @throws IOException 写入失败，或写入量超过登记大小
     */
    void writePending(StorageLink link, InputStream inputStream) throws IOException;
}
