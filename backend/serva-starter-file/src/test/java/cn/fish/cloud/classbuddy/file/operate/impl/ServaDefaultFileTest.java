package cn.fish.cloud.classbuddy.file.operate.impl;

import cn.fish.cloud.classbuddy.file.operate.LinkTokenException;
import cn.fish.cloud.classbuddy.file.operate.PresignedLink;
import cn.fish.cloud.classbuddy.file.operate.StorageLimitExceededException;
import cn.fish.cloud.classbuddy.file.operate.StorageLink;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 本地磁盘存储实现单元测试：签名令牌读写、限量写入、转正、临时区清理与路径穿越拒绝。
 */
class ServaDefaultFileTest {

    private static final String SECRET = "unit-test-link-secret";

    private static final String LINK_PREFIX = "/api/v1/storage/";

    private static final long DAY_MS = TimeUnit.DAYS.toMillis(1);

    @TempDir
    Path resourcesDir;

    private MutableClock clock;

    private ServaFileConfig config;

    private ServaDefaultFile servaFile;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(1_700_000_000_000L);
        config = new ServaFileConfig();
        config.setResourcesPath(resourcesDir.toString());
        config.setLinkSecret(SECRET);
        config.setUploadLinkTtlSeconds(900L);
        config.setDownloadLinkTtlSeconds(3600L);
        servaFile = new ServaDefaultFile(config, clock);
    }

    @Test
    void shouldReadAndWriteThroughSignedTokens() throws IOException {
        byte[] content = "hello storage".getBytes(StandardCharsets.UTF_8);
        PresignedLink upload = servaFile.presignUpload("file-1", content.length, "audio/wav");
        assertTrue(upload.url().startsWith(LINK_PREFIX));
        assertEquals(clock.millis() + TimeUnit.SECONDS.toMillis(900), upload.expiresAt());

        StorageLink uploadLink = servaFile.parseLink(tokenOf(upload));
        assertEquals(StorageLink.Operation.UPLOAD, uploadLink.operation());
        assertEquals("file-1", uploadLink.fileId());
        assertEquals(content.length, uploadLink.maxSize());

        servaFile.writePending(uploadLink, new ByteArrayInputStream(content));
        servaFile.promote("file-1");
        assertTrue(servaFile.exists("file-1"));
        assertEquals(content.length, servaFile.size("file-1"));
        try (var input = servaFile.getInputStream("file-1")) {
            assertArrayEquals(content, input.readAllBytes());
        }

        PresignedLink download = servaFile.presignDownload("file-1", "audio/wav");
        StorageLink downloadLink = servaFile.parseLink(tokenOf(download));
        assertEquals(StorageLink.Operation.DOWNLOAD, downloadLink.operation());
        assertEquals("file-1", downloadLink.fileId());
        assertEquals("audio/wav", downloadLink.contentType());
        assertEquals(clock.millis() + TimeUnit.SECONDS.toMillis(3600), download.expiresAt());
    }

    @Test
    void shouldPromotePendingFileIntoFormalArea() throws IOException {
        byte[] content = "promote me".getBytes(StandardCharsets.UTF_8);
        PresignedLink upload = servaFile.presignUpload("file-2", content.length, "text/plain");
        servaFile.writePending(servaFile.parseLink(tokenOf(upload)), new ByteArrayInputStream(content));

        assertFalse(servaFile.exists("file-2"));
        assertEquals(content.length, servaFile.pendingSize("file-2"));

        servaFile.promote("file-2");

        assertTrue(servaFile.exists("file-2"));
        assertEquals(content.length, servaFile.size("file-2"));
        assertEquals(-1L, servaFile.pendingSize("file-2"));
        assertFalse(Files.exists(resourcesDir.resolve("pending").resolve("file-2")));
    }

    @Test
    void shouldAbortPendingWriteWhenContentExceedsRegisteredSize() {
        PresignedLink upload = servaFile.presignUpload("file-3", 4, "text/plain");
        StorageLink link = servaFile.parseLink(tokenOf(upload));

        assertThrows(StorageLimitExceededException.class, () -> servaFile.writePending(link,
                new ByteArrayInputStream("12345".getBytes(StandardCharsets.UTF_8))));
        assertEquals(-1L, servaFile.pendingSize("file-3"));
    }

    @Test
    void shouldRejectTamperedAndExpiredTokens() {
        PresignedLink upload = servaFile.presignUpload("file-4", 10, "text/plain");
        String token = tokenOf(upload);
        String tampered = token.substring(0, token.length() - 1)
                + (token.endsWith("A") ? "B" : "A");

        assertThrows(LinkTokenException.class, () -> servaFile.parseLink(tampered));

        clock.advance(TimeUnit.SECONDS.toMillis(901));
        assertThrows(LinkTokenException.class, () -> servaFile.parseLink(token));
    }

    @Test
    void shouldSweepStalePendingFilesOnWrite() throws IOException {
        Path pendingDir = resourcesDir.resolve("pending");
        Files.createDirectories(pendingDir);
        Path stale = Files.writeString(pendingDir.resolve("stale-file"), "stale");
        Path recent = Files.writeString(pendingDir.resolve("recent-file"), "recent");
        Files.setLastModifiedTime(stale, FileTime.fromMillis(clock.millis() - 2 * DAY_MS));
        Files.setLastModifiedTime(recent, FileTime.fromMillis(clock.millis()));

        byte[] content = "new".getBytes(StandardCharsets.UTF_8);
        PresignedLink upload = servaFile.presignUpload("file-5", content.length, "text/plain");
        servaFile.writePending(servaFile.parseLink(tokenOf(upload)), new ByteArrayInputStream(content));

        assertFalse(Files.exists(stale));
        assertTrue(Files.exists(recent));
        assertEquals(content.length, servaFile.pendingSize("file-5"));
    }

    @Test
    void shouldRejectPathTraversalFileIds() {
        assertThrows(IllegalArgumentException.class, () -> servaFile.exists("../outside"));
        assertThrows(IllegalArgumentException.class, () -> servaFile.exists("nested/file"));
        // 签发时不解析 fileId，使用令牌时才校验，路径穿越在解析阶段被拒
        PresignedLink evil = servaFile.presignDownload("../evil", "text/plain");
        assertThrows(IllegalArgumentException.class, () -> servaFile.parseLink(tokenOf(evil)));
    }

    @Test
    void shouldAllocateUniqueSafeFileIds() {
        String first = servaFile.allocateFileId();
        String second = servaFile.allocateFileId();

        assertNotEquals(first, second);
        assertTrue(first.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]{0,127}"));
        assertTrue(second.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]{0,127}"));
    }

    private static String tokenOf(PresignedLink link) {
        assertTrue(link.url().startsWith(LINK_PREFIX));
        return link.url().substring(LINK_PREFIX.length());
    }

    /**
     * 可推进的时钟，用于覆盖令牌过期与临时区清理。
     */
    private static final class MutableClock extends Clock {

        private long millis;

        private MutableClock(long millis) {
            this.millis = millis;
        }

        private void advance(long deltaMs) {
            millis += deltaMs;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(millis);
        }

        @Override
        public long millis() {
            return millis;
        }
    }
}
