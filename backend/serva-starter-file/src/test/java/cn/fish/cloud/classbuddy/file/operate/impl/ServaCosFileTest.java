package cn.fish.cloud.classbuddy.file.operate.impl;

import cn.fish.cloud.classbuddy.file.operate.PresignedLink;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import com.qcloud.cos.COSClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URL;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * COS 实现单元测试：重点校验复制与转正的源、目标参数顺序。
 */
class ServaCosFileTest {

    private static final String BUCKET = "test-bucket-1250000000";

    private COSClient cosClient;

    private ServaCosFile servaCosFile;

    @BeforeEach
    void setUp() {
        cosClient = mock(COSClient.class);
        ServaFileConfig config = new ServaFileConfig();
        ServaFileConfig.Cos cos = new ServaFileConfig.Cos();
        cos.setBucket(BUCKET);
        cos.setRegion("ap-guangzhou");
        cos.setSecretId("test-id");
        cos.setSecretKey("test-key");
        config.setCos(cos);
        config.setUploadLinkTtlSeconds(900);
        config.setDownloadLinkTtlSeconds(3600);
        servaCosFile = new ServaCosFile(config, cosClient,
                Clock.fixed(Instant.parse("2026-12-12T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void shouldCopyFromSourceToNewResourceKey() {
        String copied = servaCosFile.copy("source-file");

        assertFalse(copied.isBlank());
        verify(cosClient).copyObject(BUCKET, "resource/source-file", BUCKET, "resource/" + copied);
    }

    @Test
    void shouldPromotePendingObjectToResource() {
        servaCosFile.promote("promoted-file");

        verify(cosClient).copyObject(BUCKET, "pending/promoted-file", BUCKET, "resource/promoted-file");
        verify(cosClient).deleteObject(BUCKET, "pending/promoted-file");
    }

    @Test
    void shouldPresignUploadToPendingKey() throws Exception {
        when(cosClient.generatePresignedUrl(any())).thenReturn(new URL("https://cos.example/pending/file"));

        PresignedLink link = servaCosFile.presignUpload("file-id", 100L, "audio/wav");

        ArgumentCaptor<com.qcloud.cos.model.GeneratePresignedUrlRequest> captor =
                ArgumentCaptor.forClass(com.qcloud.cos.model.GeneratePresignedUrlRequest.class);
        verify(cosClient).generatePresignedUrl(captor.capture());
        assertEquals(BUCKET, captor.getValue().getBucketName());
        assertEquals("pending/file-id", captor.getValue().getKey());
        assertEquals("audio/wav", captor.getValue().getContentType());
        assertEquals(Instant.parse("2026-12-12T00:15:00Z").toEpochMilli(), link.expiresAt());
    }

    @Test
    void shouldRejectSignedEndpoint() {
        assertThrows(UnsupportedOperationException.class, () -> servaCosFile.parseLink("token"));
    }

    @Test
    void shouldRejectIncompleteCosConfig() {
        ServaFileConfig config = new ServaFileConfig();
        config.setCos(new ServaFileConfig.Cos());
        assertThrows(IllegalStateException.class, () -> new ServaCosFile(config));
    }
}
