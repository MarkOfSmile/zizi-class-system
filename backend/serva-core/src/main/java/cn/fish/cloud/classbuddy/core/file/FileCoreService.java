package cn.fish.cloud.classbuddy.core.file;

import cn.fish.cloud.classbuddy.core.file.entity.SignedLinkDTO;
import cn.fish.cloud.classbuddy.core.file.entity.StorageLinkDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadRegistrationDTO;
import cn.fish.cloud.classbuddy.file.operate.StorageLink;

import java.io.InputStream;

/**
 * 文件核心服务：在存储实现之上提供上传登记凭证、读取直链与统一的 13xxx 错误码。
 *
 * <p>业务代码只依赖本服务，不感知文件落在本地磁盘还是对象存储。</p>
 */
public interface FileCoreService {

    /**
     * 判断正式区文件是否存在。
     *
     * @param fileId 文件 id
     * @return 存在返回 true
     */
    boolean exists(String fileId);

    /**
     * 正式区文件字节数。
     *
     * @param fileId 文件 id
     * @return 字节数
     */
    long size(String fileId);

    /**
     * 打开文件读取流；调用方负责关闭。
     *
     * @param fileId 文件 id
     * @return 文件输入流
     */
    InputStream openInputStream(String fileId);

    /**
     * 删除文件及其临时区对象；文件不存在时静默。
     *
     * @param fileId 文件 id
     */
    void delete(String fileId);

    /**
     * 复制文件，返回副本文件 id。
     *
     * @param fileId 文件 id
     * @return 副本文件 id
     */
    String copy(String fileId);

    /**
     * 服务端按指定文件 id 写入正式区，供存量迁移使用。
     *
     * @param inputStream 文件流
     * @param fileId      文件 id
     * @param size        内容字节数
     */
    void upload(InputStream inputStream, String fileId, long size);

    /**
     * 申请上传登记：分配文件 id，签发登记凭证与预签名上传地址。
     *
     * @param fileName    原始文件名
     * @param contentType 内容类型
     * @param size        文件大小（字节）
     * @param issuer      签发人用户 id
     * @return 凭证与直传地址
     */
    UploadGrantDTO grantUpload(String fileName, String contentType, long size, Long issuer);

    /**
     * 校验上传登记凭证。
     *
     * @param uploadToken 上传登记凭证
     * @param user        当前用户 id
     * @return 登记信息
     */
    UploadRegistrationDTO resolveUpload(String uploadToken, Long user);

    /**
     * 核对临时区对象存在且大小与登记一致，然后转正。
     *
     * @param fileId 文件 id
     * @param size   登记的文件大小（字节）
     */
    void promoteUpload(String fileId, long size);

    /**
     * 签发带时效的读取直链。
     *
     * @param fileId      文件 id
     * @param contentType 读取时应返回的内容类型
     * @return 直链与过期时间
     */
    SignedLinkDTO signDownload(String fileId, String contentType);

    /**
     * 解析签名端点令牌；只有本地磁盘模式会签发这种令牌。
     *
     * @param token    签名端点令牌
     * @param expected 期望的操作，令牌操作不符视为无效
     * @return 直链信息
     */
    StorageLinkDTO parseLink(String token, StorageLink.Operation expected);

    /**
     * 按签名端点令牌把请求体写入临时区；写入量超过登记大小即中止并丢弃。
     *
     * @param link          直链信息
     * @param contentLength 请求声明的内容长度，未知时为空
     * @param inputStream   请求体
     */
    void writeByLink(StorageLinkDTO link, Long contentLength, InputStream inputStream);
}
