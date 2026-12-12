package cn.fish.cloud.classbuddy.core.file.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.entity.SignedLinkDTO;
import cn.fish.cloud.classbuddy.core.file.entity.StorageLinkDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadRegistrationDTO;
import cn.fish.cloud.classbuddy.core.file.support.UploadTokenCodec;
import cn.fish.cloud.classbuddy.file.operate.LinkTokenException;
import cn.fish.cloud.classbuddy.file.operate.PresignedLink;
import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import cn.fish.cloud.classbuddy.file.operate.StorageLimitExceededException;
import cn.fish.cloud.classbuddy.file.operate.StorageLink;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

/**
 * 文件核心服务实现：把存储实现的异常统一转换为 13xxx 错误码。
 */
@Service
@RequiredArgsConstructor
public class FileCoreServiceImpl implements FileCoreService {

    private static final String UPLOAD_METHOD = "PUT";

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private final ServaFile servaFile;

    private final ServaFileConfig servaFileConfig;

    @Override
    public boolean exists(String fileId) {
        try {
            return servaFile.exists(fileId);
        }
        catch (RuntimeException e) {
            throw readFailed(e);
        }
    }

    @Override
    public long size(String fileId) {
        try {
            return servaFile.size(fileId);
        }
        catch (IOException | RuntimeException e) {
            throw readFailed(e);
        }
    }

    @Override
    public InputStream openInputStream(String fileId) {
        if (fileId == null || !exists(fileId)) {
            throw ExampleErrorCode.FILE_NOT_FOUND.toException();
        }
        try {
            return servaFile.getInputStream(fileId);
        }
        catch (IOException | RuntimeException e) {
            throw readFailed(e);
        }
    }

    @Override
    public void delete(String fileId) {
        try {
            servaFile.delete(fileId);
        }
        catch (RuntimeException e) {
            throw readFailed(e);
        }
    }

    @Override
    public String copy(String fileId) {
        try {
            return servaFile.copy(fileId);
        }
        catch (RuntimeException e) {
            throw readFailed(e);
        }
    }

    @Override
    public void upload(InputStream inputStream, String fileId, long size) {
        if (inputStream == null) {
            throw ExampleErrorCode.FILE_EMPTY.toException();
        }
        try {
            servaFile.upload(inputStream, fileId, size);
        }
        catch (RuntimeException e) {
            throw readFailed(e);
        }
    }

    @Override
    public UploadGrantDTO grantUpload(String fileName, String contentType, long size, Long issuer) {
        String fileId = servaFile.allocateFileId();
        String name = fileName == null || fileName.isBlank() ? fileId : fileName.trim();
        String type = contentType == null || contentType.isBlank() ? DEFAULT_CONTENT_TYPE : contentType.trim();
        long expiresAt = System.currentTimeMillis() + servaFileConfig.getUploadLinkTtlSeconds() * 1000;
        String uploadToken = UploadTokenCodec.issue(linkSecret(),
                new UploadRegistrationDTO(fileId, name, type, size, issuer), expiresAt);
        PresignedLink link;
        try {
            link = servaFile.presignUpload(fileId, size, type);
        }
        catch (RuntimeException e) {
            throw readFailed(e);
        }
        return new UploadGrantDTO(uploadToken, link.url(), UPLOAD_METHOD, link.expiresAt());
    }

    @Override
    public UploadRegistrationDTO resolveUpload(String uploadToken, Long user) {
        UploadRegistrationDTO registration;
        try {
            registration = UploadTokenCodec.verify(linkSecret(), uploadToken, System.currentTimeMillis());
        }
        catch (LinkTokenException e) {
            throw ExampleErrorCode.UPLOAD_TOKEN_INVALID.toException();
        }
        if (user == null || !user.equals(registration.issuer())) {
            throw ExampleErrorCode.UPLOAD_TOKEN_INVALID.toException();
        }
        return registration;
    }

    @Override
    public void promoteUpload(String fileId, long size) {
        long pendingSize;
        try {
            pendingSize = servaFile.pendingSize(fileId);
        }
        catch (RuntimeException e) {
            throw readFailed(e);
        }
        if (pendingSize != size) {
            throw ExampleErrorCode.UPLOAD_MISMATCH.toException();
        }
        try {
            servaFile.promote(fileId);
        }
        catch (RuntimeException e) {
            // 转正失败时清掉临时区对象，避免未登记对象长期占用存储。
            try {
                servaFile.delete(fileId);
            }
            catch (RuntimeException ignored) {
                // 清理失败不覆盖原始异常
            }
            throw readFailed(e);
        }
    }

    @Override
    public SignedLinkDTO signDownload(String fileId, String contentType) {
        try {
            PresignedLink link = servaFile.presignDownload(fileId, contentType);
            return new SignedLinkDTO(link.url(), link.expiresAt());
        }
        catch (RuntimeException e) {
            throw readFailed(e);
        }
    }

    @Override
    public StorageLinkDTO parseLink(String token, StorageLink.Operation expected) {
        StorageLink link;
        try {
            link = servaFile.parseLink(token);
        }
        catch (UnsupportedOperationException | LinkTokenException | IllegalArgumentException e) {
            throw ExampleErrorCode.STORAGE_LINK_INVALID.toException();
        }
        if (link.operation() != expected) {
            throw ExampleErrorCode.STORAGE_LINK_INVALID.toException();
        }
        return new StorageLinkDTO(link.operation(), link.fileId(), link.maxSize(), link.contentType());
    }

    @Override
    public void writeByLink(StorageLinkDTO link, Long contentLength, InputStream inputStream) {
        if (link.operation() != StorageLink.Operation.UPLOAD) {
            throw ExampleErrorCode.STORAGE_LINK_INVALID.toException();
        }
        if (contentLength != null && contentLength > link.maxSize()) {
            throw ExampleErrorCode.UPLOAD_MISMATCH.toException();
        }
        try {
            servaFile.writePending(new StorageLink(StorageLink.Operation.UPLOAD, link.fileId(), link.maxSize(), null),
                    inputStream);
        }
        catch (StorageLimitExceededException e) {
            throw ExampleErrorCode.UPLOAD_MISMATCH.toException();
        }
        catch (IOException | RuntimeException e) {
            throw readFailed(e);
        }
    }

    private String linkSecret() {
        String secret = servaFileConfig.getLinkSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("serva.file.link-secret 未配置");
        }
        return secret;
    }

    private static BusinessException readFailed(Exception cause) {
        return new BusinessException(ExampleErrorCode.FILE_READ_FAILED.getCode(),
                ExampleErrorCode.FILE_READ_FAILED.getMessage(), cause);
    }
}
