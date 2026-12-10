package cn.fish.cloud.classbuddy.core.file;

import java.io.InputStream;

/**
 * 文件核心服务：统一封装文件存储读写。
 */
public interface FileCoreService {

    /**
     * 上传文件流。
     *
     * @param inputStream 文件流
     * @return 文件 id
     */
    String upload(InputStream inputStream);

    /**
     * 判断文件是否存在。
     *
     * @param fileId 文件 id
     * @return 存在返回 true
     */
    boolean exists(String fileId);

    /**
     * 打开文件读取流。
     *
     * @param fileId 文件 id
     * @return 文件输入流
     */
    InputStream openInputStream(String fileId);

    /**
     * 删除文件。
     *
     * @param fileId 文件 id
     */
    void delete(String fileId);
}
