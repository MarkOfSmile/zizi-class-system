package cn.fish.cloud.classbuddy.core.file;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.file.entity.SignedLinkDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadRegistrationDTO;
import cn.fish.cloud.classbuddy.core.file.impl.FileCoreServiceImpl;
import cn.fish.cloud.classbuddy.file.operate.PresignedLink;
import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import cn.fish.cloud.classbuddy.file.operate.StorageLink;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 文件核心服务单元测试：上传登记凭证的签发与校验、直链签发与转正出错映射。
 */
@ExtendWith(MockitoExtension.class)
class FileCoreServiceImplTest {

    private static final String SECRET = "{{SECRET_e8sckzo1}}";

    private static final long ISSUER = 7L;

    @Mock
    private ServaFile servaFile;

    private ServaFileConfig config;

    private FileCoreServiceImpl fileCoreService;

    @BeforeEach
    void setUp() {
        config = new ServaFileConfig();
        config.setLinkSecret(SECRET);
        config.setUploadLinkTtlSeconds(900L);
        config.setDownloadLinkTtlSeconds(3600L);
        fileCoreService = new FileCoreServiceImpl(servaFile, config);
    }

    @Test
    void shouldGrantUploadWithBoundRegistration() {
        stubGrant("file-1", "a.wav", "audio/wav", 100L, ISSUER);

        UploadGrantDTO grant = fileCoreService.grantUpload("a.wav", "audio/wav", 100L, ISSUER);

        assertNotNull(grant.uploadToken());
        assertEquals("/api/v1/storage/upload-token", grant.url());
        assertEquals("PUT", grant.method());
        assertEquals(1234L, grant.expiresAt());

        UploadRegistrationDTO registration = fileCoreService.resolveUpload(grant.uploadToken(), ISSUER);
        assertEquals("file-1", registration.fileId());
        assertEquals("a.wav", registration.fileName());
        assertEquals("audio/wav", registration.contentType());
        assertEquals(100L, registration.size());
        assertEquals(ISSUER, registration.issuer());
    }

    @Test
    void shouldRejectTamperedUploadToken() {
        stubGrant("file-1", "a.wav", "audio/wav", 100L, ISSUER);
        String token = fileCoreService.grantUpload("a.wav", "audio/wav", 100L, ISSUER).uploadToken();
        // base64url 末尾字符含填充位，翻转末位可能解码为同一字节，这里改签名的中间字符。
        int index = token.length() - 5;
        char replacement = token.charAt(index) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, index) + replacement + token.substring(index + 1);

        assertCode("13004", () -> fileCoreService.resolveUpload(tampered, ISSUER));
    }

    @Test
    void shouldRejectExpiredUploadToken() {
        config.setUploadLinkTtlSeconds(-1L);
        stubGrant("file-1", "a.wav", "audio/wav", 100L, ISSUER);
        String token = fileCoreService.grantUpload("a.wav", "audio/wav", 100L, ISSUER).uploadToken();

        assertCode("13004", () -> fileCoreService.resolveUpload(token, ISSUER));
    }

    @Test
    void shouldRejectUploadTokenIssuedByAnotherUser() {
        stubGrant("file-1", "a.wav", "audio/wav", 100L, ISSUER);
        String token = fileCoreService.grantUpload("a.wav", "audio/wav", 100L, ISSUER).uploadToken();

        assertCode("13004", () -> fileCoreService.resolveUpload(token, 8L));
        assertCode("13004", () -> fileCoreService.resolveUpload(token, null));
    }

    @Test
    void shouldRejectPromoteWhenPendingSizeMismatches() {
        when(servaFile.pendingSize("file-1")).thenReturn(4L);

        assertCode("13005", () -> fileCoreService.promoteUpload("file-1", 5L));
        verify(servaFile, never()).promote(anyString());
    }

    @Test
    void shouldRejectPromoteWhenPendingObjectIsMissing() {
        when(servaFile.pendingSize("file-1")).thenReturn(-1L);

        assertCode("13005", () -> fileCoreService.promoteUpload("file-1", 5L));
        verify(servaFile, never()).promote(anyString());
    }

    @Test
    void shouldPromoteWhenPendingSizeMatches() {
        when(servaFile.pendingSize("file-1")).thenReturn(5L);

        fileCoreService.promoteUpload("file-1", 5L);

        verify(servaFile).promote("file-1");
    }

    @Test
    void shouldSignDownloadLink() {
        when(servaFile.presignDownload("file-1", "audio/wav"))
                .thenReturn(new PresignedLink("/api/v1/storage/download-token", 5678L));

        SignedLinkDTO link = fileCoreService.signDownload("file-1", "audio/wav");

        assertEquals("/api/v1/storage/download-token", link.url());
        assertEquals(5678L, link.expiresAt());
    }

    @Test
    void shouldRejectLinkWithUnexpectedOperation() {
        when(servaFile.parseLink("token"))
                .thenReturn(new StorageLink(StorageLink.Operation.DOWNLOAD, "file-1", 0L, "audio/wav"));

        assertCode("13006", () -> fileCoreService.parseLink("token", StorageLink.Operation.UPLOAD));
    }

    @Test
    void shouldWrapStorageFailureAsReadFailed() throws Exception {
        when(servaFile.size("file-1")).thenThrow(new IllegalStateException("boom"));

        assertCode("13003", () -> fileCoreService.size("file-1"));
    }

    /**
     * 上传登记的前置桩：分配文件 id 并返回固定的预签名地址。
     */
    private void stubGrant(String fileId, String fileName, String contentType, long size, long issuer) {
        when(servaFile.allocateFileId()).thenReturn(fileId);
        when(servaFile.presignUpload(eq(fileId), anyLong(), anyString()))
                .thenReturn(new PresignedLink("/api/v1/storage/upload-token", 1234L));
    }

    private static void assertCode(String code, Executable executable) {
        BusinessException exception = assertThrows(BusinessException.class, executable);
        assertEquals(code, exception.getCode());
    }
}
