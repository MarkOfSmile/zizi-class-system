package cn.fish.cloud.classbuddy.file.operate.impl;

import cn.fish.cloud.classbuddy.file.operate.LinkTokenException;
import cn.fish.cloud.classbuddy.file.operate.PresignedLink;
import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import cn.fish.cloud.classbuddy.file.operate.StorageLimitExceededException;
import cn.fish.cloud.classbuddy.file.operate.StorageLink;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import cn.fish.cloud.classbuddy.file.util.SignedTokenCodec;
import cn.hutool.core.lang.id.NanoId;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 本地磁盘实现：正式区平铺在根目录，临时区在 {@code pending/} 子目录；
 * 用签名端点令牌模拟对象存储的直传与直链，供开发与自动化测试使用。
 */
@Slf4j
public class ServaDefaultFile implements ServaFile {

    private static final String PENDING_DIR = "pending";

    /** 未登记的临时区文件保留时长：1 天，与对象存储的生命周期规则一致 */
    private static final long PENDING_MAX_AGE_MS = TimeUnit.DAYS.toMillis(1);

    private static final String LINK_PATH = "/api/v1/storage/";

    private static final String OPERATION_UPLOAD = "U";

    private static final String OPERATION_DOWNLOAD = "D";

    private static final String CLAIM_OPERATION = "op";

    private static final String CLAIM_FILE = "f";

    private static final String CLAIM_MAX_SIZE = "s";

    private static final String CLAIM_CONTENT_TYPE = "t";

    private static final int BUFFER_SIZE = 8192;

    /** 文件 id 以字母、数字、下划线或连字符开头，其后只允许字母、数字、下划线、连字符与点，杜绝路径穿越 */
    private static final Pattern SAFE_FILE_ID = Pattern.compile("[A-Za-z0-9_-][A-Za-z0-9_.-]{0,127}");

    private final ServaFileConfig servaFileConfig;

    private final Clock clock;

    public ServaDefaultFile(ServaFileConfig servaFileConfig) {
        this(servaFileConfig, Clock.systemDefaultZone());
    }

    ServaDefaultFile(ServaFileConfig servaFileConfig, Clock clock) {
        this.servaFileConfig = servaFileConfig;
        this.clock = clock;
        if (servaFileConfig.getLinkSecret() == null || servaFileConfig.getLinkSecret().isBlank()) {
            throw new IllegalStateException("serva.file.link-secret 未配置");
        }
    }

    private String linkSecret() {
        return servaFileConfig.getLinkSecret();
    }

    private long expiresAt(long ttlSeconds) {
        return clock.millis() + TimeUnit.SECONDS.toMillis(ttlSeconds);
    }

    private Path root() {
        return Paths.get(servaFileConfig.getResourcesPath());
    }

    private Path pendingDir() {
        return root().resolve(PENDING_DIR);
    }

    private File formalFile(String fileId) {
        return root().resolve(requireSafeFileId(fileId)).toFile();
    }

    private File pendingFile(String fileId) {
        return pendingDir().resolve(requireSafeFileId(fileId)).toFile();
    }

    private static String requireSafeFileId(String fileId) {
        if (fileId == null || !SAFE_FILE_ID.matcher(fileId).matches()) {
            throw new IllegalArgumentException("非法文件 id");
        }
        return fileId;
    }

    private StorageLink toLink(Map<String, Object> claims) {
        String fileId = stringOf(claims.get(CLAIM_FILE));
        requireSafeFileId(fileId);
        if (OPERATION_UPLOAD.equals(stringOf(claims.get(CLAIM_OPERATION)))) {
            Object maxSize = claims.get(CLAIM_MAX_SIZE);
            return new StorageLink(StorageLink.Operation.UPLOAD, fileId,
                    maxSize instanceof Number number ? number.longValue() : 0L, null);
        }
        if (OPERATION_DOWNLOAD.equals(stringOf(claims.get(CLAIM_OPERATION)))) {
            return new StorageLink(StorageLink.Operation.DOWNLOAD, fileId, 0L,
                    stringOf(claims.get(CLAIM_CONTENT_TYPE)));
        }
        throw new LinkTokenException("签名令牌操作不合法");
    }

    private static String stringOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    /**
     * 限量写入：累计写入量超过登记大小立即中止。
     */
    private static void copyLimited(InputStream inputStream, Path target, long maxSize) throws IOException {
        try (OutputStream output = Files.newOutputStream(target)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            long total = 0;
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                total += read;
                if (total > maxSize) {
                    throw new StorageLimitExceededException("写入量超过登记大小");
                }
                output.write(buffer, 0, read);
            }
        }
    }

    /**
     * 清理临时区中超过保留时长的未登记文件；失败只记录日志。
     */
    private void sweepStalePending(Path pendingDir) {
        long deadline = clock.millis() - PENDING_MAX_AGE_MS;
        try (Stream<Path> files = Files.list(pendingDir)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                try {
                    if (Files.isRegularFile(file) && Files.getLastModifiedTime(file).toMillis() < deadline) {
                        Files.deleteIfExists(file);
                    }
                }
                catch (IOException e) {
                    log.debug("清理临时区文件失败，file={}", file);
                }
            }
        }
        catch (IOException e) {
            log.debug("读取临时区目录失败，dir={}", pendingDir);
        }
    }

    private static void deleteQuietly(File file) {
        try {
            Files.deleteIfExists(file.toPath());
        }
        catch (IOException e) {
            log.warn("删除文件失败，file={}", file, e);
        }
    }

    @Override
    public String allocateFileId() {
        return NanoId.randomNanoId();
    }

    @Override
    public void upload(InputStream inputStream, String fileId, long size) {
        Path target = formalFile(fileId).toPath();
        try {
            Files.createDirectories(target.getParent());
            Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException e) {
            throw new UncheckedIOException("写入文件失败：" + fileId, e);
        }
    }

    @Override
    public String copy(String fileId) {
        String newFileId = allocateFileId();
        try {
            Files.copy(formalFile(fileId).toPath(), formalFile(newFileId).toPath());
        }
        catch (IOException e) {
            throw new UncheckedIOException("复制文件失败：" + fileId, e);
        }
        return newFileId;
    }

    @Override
    public void delete(String... fileId) {
        for (String id : fileId) {
            if (id == null || id.isBlank()) {
                continue;
            }
            deleteQuietly(formalFile(id));
            deleteQuietly(pendingFile(id));
        }
    }

    @Override
    public boolean exists(String fileId) {
        return Files.isRegularFile(formalFile(fileId).toPath());
    }

    @Override
    public long size(String fileId) throws IOException {
        return Files.size(formalFile(fileId).toPath());
    }

    @Override
    public InputStream getInputStream(String fileId) throws IOException {
        return Files.newInputStream(formalFile(fileId).toPath());
    }

    @Override
    public PresignedLink presignUpload(String fileId, long maxSize, String contentType) {
        long expiresAt = expiresAt(servaFileConfig.getUploadLinkTtlSeconds());
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put(CLAIM_OPERATION, OPERATION_UPLOAD);
        claims.put(CLAIM_FILE, fileId);
        claims.put(CLAIM_MAX_SIZE, maxSize);
        return new PresignedLink(LINK_PATH + SignedTokenCodec.issue(linkSecret(), claims, expiresAt), expiresAt);
    }

    @Override
    public PresignedLink presignDownload(String fileId, String contentType) {
        long expiresAt = expiresAt(servaFileConfig.getDownloadLinkTtlSeconds());
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put(CLAIM_OPERATION, OPERATION_DOWNLOAD);
        claims.put(CLAIM_FILE, fileId);
        claims.put(CLAIM_CONTENT_TYPE, contentType);
        return new PresignedLink(LINK_PATH + SignedTokenCodec.issue(linkSecret(), claims, expiresAt), expiresAt);
    }

    @Override
    public long pendingSize(String fileId) {
        File pending = pendingFile(fileId);
        return pending.isFile() ? pending.length() : -1L;
    }

    @Override
    public void promote(String fileId) {
        Path pending = pendingFile(fileId).toPath();
        if (!Files.isRegularFile(pending)) {
            throw new IllegalStateException("临时区对象不存在：" + fileId);
        }
        try {
            Files.move(pending, formalFile(fileId).toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException e) {
            throw new UncheckedIOException("转正文件失败：" + fileId, e);
        }
    }

    @Override
    public StorageLink parseLink(String token) {
        return toLink(SignedTokenCodec.verify(linkSecret(), token, clock.millis()));
    }

    @Override
    public void writePending(StorageLink link, InputStream inputStream) throws IOException {
        if (link.operation() != StorageLink.Operation.UPLOAD) {
            throw new LinkTokenException("签名令牌操作不合法");
        }
        Path pendingDir = pendingDir();
        Files.createDirectories(pendingDir);
        sweepStalePending(pendingDir);
        Path temp = Files.createTempFile(pendingDir, "upload-", ".part");
        boolean completed = false;
        try {
            copyLimited(inputStream, temp, link.maxSize());
            Files.move(temp, pendingFile(link.fileId()).toPath(), StandardCopyOption.REPLACE_EXISTING);
            completed = true;
        }
        finally {
            if (!completed) {
                deleteQuietly(temp.toFile());
            }
        }
    }
}
