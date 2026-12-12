package cn.fish.cloud.classbuddy.file.operate.impl;

import cn.fish.cloud.classbuddy.file.operate.PresignedLink;
import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import cn.fish.cloud.classbuddy.file.operate.StorageLink;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import cn.hutool.core.lang.id.NanoId;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.model.GeneratePresignedUrlRequest;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.ResponseHeaderOverrides;
import com.qcloud.cos.region.Region;
import org.springframework.beans.factory.DisposableBean;

import java.io.InputStream;
import java.time.Clock;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * 腾讯云 COS 实现：私有桶，临时区 {@code pending/<fileId>}，正式区 {@code resource/<fileId>}。
 *
 * <p>客户端直传与读取都直接面向 COS，服务器只在转码定位、复制与迁移时访问对象。
 * COS 模式不支持签名端点。</p>
 */
public class ServaCosFile implements ServaFile, DisposableBean {

    private static final String PENDING_PREFIX = "pending/";

    private static final String RESOURCE_PREFIX = "resource/";

    private static final int CONNECTION_TIMEOUT_MS = 10_000;

    private static final int SOCKET_TIMEOUT_MS = 60_000;

    private final ServaFileConfig servaFileConfig;

    private final COSClient cosClient;

    private final String bucket;

    private final Clock clock;

    public ServaCosFile(ServaFileConfig servaFileConfig) {
        this(servaFileConfig, createClient(requireComplete(servaFileConfig)), Clock.systemDefaultZone());
    }

    ServaCosFile(ServaFileConfig servaFileConfig, COSClient cosClient, Clock clock) {
        this.servaFileConfig = servaFileConfig;
        this.cosClient = cosClient;
        this.bucket = requireComplete(servaFileConfig).getBucket();
        this.clock = clock;
    }

    private static ServaFileConfig.Cos requireComplete(ServaFileConfig config) {
        ServaFileConfig.Cos cos = config.getCos();
        if (cos == null) {
            throw new IllegalStateException("serva.file.cos 未配置");
        }
        String missing = firstBlank(
                cos.getBucket(), "serva.file.cos.bucket",
                cos.getRegion(), "serva.file.cos.region",
                cos.getSecretId(), "serva.file.cos.secret-id",
                cos.getSecretKey(), "serva.file.cos.secret-key");
        if (missing != null) {
            throw new IllegalStateException("cos 存储配置缺失：" + missing);
        }
        return cos;
    }

    private static String firstBlank(String... pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            if (pairs[i] == null || pairs[i].isBlank()) {
                return pairs[i + 1];
            }
        }
        return null;
    }

    private static COSClient createClient(ServaFileConfig.Cos cos) {
        ClientConfig clientConfig = new ClientConfig(new Region(cos.getRegion()));
        clientConfig.setConnectionTimeout(CONNECTION_TIMEOUT_MS);
        clientConfig.setSocketTimeout(SOCKET_TIMEOUT_MS);
        return new COSClient(new BasicCOSCredentials(cos.getSecretId(), cos.getSecretKey()), clientConfig);
    }

    private static String pendingKey(String fileId) {
        return PENDING_PREFIX + fileId;
    }

    private static String resourceKey(String fileId) {
        return RESOURCE_PREFIX + fileId;
    }

    private Date expiry(long ttlSeconds) {
        return new Date(clock.millis() + TimeUnit.SECONDS.toMillis(ttlSeconds));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Override
    public String allocateFileId() {
        return NanoId.randomNanoId();
    }

    @Override
    public void upload(InputStream inputStream, String fileId, long size) {
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(size);
        cosClient.putObject(bucket, resourceKey(fileId), inputStream, metadata);
    }

    @Override
    public String copy(String fileId) {
        String newFileId = allocateFileId();
        cosClient.copyObject(bucket, resourceKey(fileId), bucket, resourceKey(newFileId));
        return newFileId;
    }

    @Override
    public void delete(String... fileId) {
        for (String id : fileId) {
            if (!hasText(id)) {
                continue;
            }
            cosClient.deleteObject(bucket, resourceKey(id));
            cosClient.deleteObject(bucket, pendingKey(id));
        }
    }

    @Override
    public boolean exists(String fileId) {
        return cosClient.doesObjectExist(bucket, resourceKey(fileId));
    }

    @Override
    public long size(String fileId) {
        return cosClient.getObjectMetadata(bucket, resourceKey(fileId)).getContentLength();
    }

    @Override
    public InputStream getInputStream(String fileId) {
        return cosClient.getObject(bucket, resourceKey(fileId)).getObjectContent();
    }

    @Override
    public PresignedLink presignUpload(String fileId, long maxSize, String contentType) {
        long expiresAt = expiry(servaFileConfig.getUploadLinkTtlSeconds()).getTime();
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucket, pendingKey(fileId),
                HttpMethodName.PUT);
        request.setExpiration(new Date(expiresAt));
        if (hasText(contentType)) {
            request.setContentType(contentType);
        }
        return new PresignedLink(cosClient.generatePresignedUrl(request).toString(), expiresAt);
    }

    @Override
    public PresignedLink presignDownload(String fileId, String contentType) {
        long expiresAt = expiry(servaFileConfig.getDownloadLinkTtlSeconds()).getTime();
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucket, resourceKey(fileId),
                HttpMethodName.GET);
        request.setExpiration(new Date(expiresAt));
        if (hasText(contentType)) {
            ResponseHeaderOverrides headers = new ResponseHeaderOverrides();
            headers.setContentType(contentType);
            request.setResponseHeaders(headers);
        }
        return new PresignedLink(cosClient.generatePresignedUrl(request).toString(), expiresAt);
    }

    @Override
    public long pendingSize(String fileId) {
        String key = pendingKey(fileId);
        return cosClient.doesObjectExist(bucket, key) ? cosClient.getObjectMetadata(bucket, key).getContentLength()
                : -1L;
    }

    @Override
    public void promote(String fileId) {
        cosClient.copyObject(bucket, pendingKey(fileId), bucket, resourceKey(fileId));
        cosClient.deleteObject(bucket, pendingKey(fileId));
    }

    @Override
    public StorageLink parseLink(String token) {
        throw new UnsupportedOperationException("对象存储不支持签名端点");
    }

    @Override
    public void writePending(StorageLink link, InputStream inputStream) {
        throw new UnsupportedOperationException("对象存储不支持签名端点");
    }

    @Override
    public void destroy() {
        cosClient.shutdown();
    }
}
