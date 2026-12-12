package cn.fish.cloud.classbuddy.boot;

import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.entity.SignedLinkDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 存储端点应用级测试：限量写入、签名校验、Range 读取、对象缺失与存量迁移。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StorageApplicationTest {

    private static final String STORAGE_PREFIX = "/api/v1/storage/";

    private static final String PHONE = "13800138999";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ServaFile servaFile;

    @Autowired
    private FileCoreService fileCoreService;

    @Test
    void shouldRejectUploadBodyLargerThanRegisteredSize() throws Exception {
        UploadGrantDTO grant = fileCoreService.grantUpload("limit.wav", "audio/wav", 4L, 1L);
        assertEquals("PUT", grant.method());
        assertTrue(grant.url().startsWith(STORAGE_PREFIX));

        mockMvc.perform(put(grant.url())
                        .contentType(MediaType.parseMediaType("audio/wav"))
                        .content("12345".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("13005"));
    }

    @Test
    void shouldRejectTamperedStorageToken() throws Exception {
        mockMvc.perform(get("/api/v1/storage/tampered-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("13006"));
    }

    @Test
    void shouldServeRangeFromSignedDownloadLink() throws Exception {
        byte[] bytes = "0123456789".getBytes(StandardCharsets.UTF_8);
        String fileId = servaFile.allocateFileId();
        fileCoreService.upload(new ByteArrayInputStream(bytes), fileId, bytes.length);

        SignedLinkDTO link = fileCoreService.signDownload(fileId, "text/plain");
        String token = link.url().substring(STORAGE_PREFIX.length());

        mockMvc.perform(get("/api/v1/storage/" + token).header(HttpHeaders.RANGE, "bytes=2-5"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 2-5/" + bytes.length))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, "4"))
                .andExpect(content().bytes(new byte[]{'2', '3', '4', '5'}));
    }

    @Test
    void shouldRejectRangeBeyondObjectLength() throws Exception {
        byte[] bytes = "0123456789".getBytes(StandardCharsets.UTF_8);
        String fileId = servaFile.allocateFileId();
        fileCoreService.upload(new ByteArrayInputStream(bytes), fileId, bytes.length);
        String token = fileCoreService.signDownload(fileId, "text/plain").url()
                .substring(STORAGE_PREFIX.length());

        mockMvc.perform(get("/api/v1/storage/" + token).header(HttpHeaders.RANGE, "bytes=99999999-"))
                .andExpect(status().isRequestedRangeNotSatisfiable())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes */" + bytes.length))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, "0"));
    }

    @Test
    void shouldReturnNotFoundForRemovedLegacyEndpoints() throws Exception {
        String auth = "Bearer " + login();
        String homework = "/api/v1/homeworks/1";

        expectNotFound(get("/api/v1/files").header(HttpHeaders.AUTHORIZATION, auth));
        expectNotFound(post("/api/v1/files").header(HttpHeaders.AUTHORIZATION, auth));
        expectNotFound(delete("/api/v1/files").header(HttpHeaders.AUTHORIZATION, auth));
        expectNotFound(post("/api/v1/speech/evaluations").header(HttpHeaders.AUTHORIZATION, auth));
        expectNotFound(post(homework + "/speech-evaluations").header(HttpHeaders.AUTHORIZATION, auth));
        // 学生照片流 GET 已下线；同一路径仍保留删除照片的 DELETE 映射，因此返回 405 而不是 404。
        mockMvc.perform(get(homework + "/writing/photos/1").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isMethodNotAllowed());
        expectNotFound(get("/api/v1/teacher/homeworks/1/members/1/writing/photos/1")
                .header(HttpHeaders.AUTHORIZATION, auth));
    }

    @Test
    void shouldReturnNotFoundForMissingObject() throws Exception {
        String fileId = "missing-" + System.nanoTime();
        SignedLinkDTO link = fileCoreService.signDownload(fileId, "text/plain");
        String token = link.url().substring(STORAGE_PREFIX.length());

        mockMvc.perform(get("/api/v1/storage/" + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("13002"));
    }

    @Test
    void shouldMigrateLocalDirectoryIdempotently(@TempDir Path sourceDir) throws Exception {
        String prefix = "migrate-" + System.nanoTime() + "-";
        List<String> names = List.of(prefix + "a.txt", prefix + "b.txt", prefix + "c.txt");
        for (String name : names) {
            Files.writeString(sourceDir.resolve(name), "content-of-" + name);
        }

        JsonNode first = migrate(login(), sourceDir);
        assertEquals(3, first.path("migrated").asInt());
        assertEquals(0, first.path("skipped").asInt());
        assertEquals(0, first.path("failed").size());
        for (String name : names) {
            assertTrue(servaFile.exists(name));
            assertEquals(("content-of-" + name).getBytes(StandardCharsets.UTF_8).length,
                    fileCoreService.size(name));
        }

        JsonNode second = migrate(login(), sourceDir);
        assertEquals(0, second.path("migrated").asInt());
        assertEquals(3, second.path("skipped").asInt());
        assertEquals(0, second.path("failed").size());
    }

    private void expectNotFound(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isNotFound())
                .andExpect(content().string(""));
    }

    private JsonNode migrate(String token, Path sourceDir) throws Exception {
        String body = objectMapper.createObjectNode().put("sourceDir", sourceDir.toString()).toString();
        String json = mockMvc.perform(post("/api/v1/internal/storage/migrate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data");
    }

    private String login() throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/phone-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + PHONE + "\",\"password\":\"111111\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data").path("token").asText();
    }
}
