package cn.fish.cloud.classbuddy.boot;

import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.entity.SignedLinkDTO;
import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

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
 * 应用级冒烟测试：Spring 装配、JWT 鉴权、笔记 CRUD 与分页，以及签名存储端点的读取能力。
 *
 * <p>使用 H2 内存库（PostgreSQL 兼容模式），不依赖外部数据库与对象存储。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClassBuddyApplicationTest {

    private static final String PHONE = "13800138000";

    private static final String STORAGE_PREFIX = "/api/v1/storage/";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ServaFile servaFile;

    @Autowired
    private FileCoreService fileCoreService;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM cs_note");
        jdbcTemplate.update("DELETE FROM cs_user");
    }

    @Test
    void shouldLoginAndCrudNotesWithPagination() throws Exception {
        String token = login(PHONE);

        for (int i = 1; i <= 3; i++) {
            mockMvc.perform(post("/api/v1/notes")
                            .header(HttpHeaders.AUTHORIZATION, bearer(token))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"笔记" + i + "\",\"content\":\"content-" + i + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("200"))
                    .andExpect(jsonPath("$.data.id").isString());
        }

        JsonNode firstPage = readPage(token, 1, 2);
        assertEquals(3, firstPage.path("pageParam").path("total").asInt());
        assertEquals(2, firstPage.path("data").size());
        JsonNode secondPage = readPage(token, 2, 2);
        assertEquals(1, secondPage.path("data").size());

        String noteId = firstPage.path("data").get(0).path("id").asText();
        mockMvc.perform(put("/api/v1/notes/" + noteId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"已编辑\",\"content\":\"updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.title").value("已编辑"));

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.phone").value(PHONE))
                .andExpect(jsonPath("$.data.admin").value(false));

        mockMvc.perform(delete("/api/v1/notes/" + noteId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"));
        assertEquals(2, readPage(token, 1, 20).path("pageParam").path("total").asInt());
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("303"));
    }

    @Test
    void shouldReadStoredFileThroughSignedStorageLink() throws Exception {
        byte[] bytes = "hello storage".getBytes(StandardCharsets.UTF_8);
        String fileId = servaFile.allocateFileId();
        fileCoreService.upload(new ByteArrayInputStream(bytes), fileId, bytes.length);
        assertTrue(servaFile.exists(fileId));

        SignedLinkDTO link = fileCoreService.signDownload(fileId, "text/plain");
        assertTrue(link.url().startsWith(STORAGE_PREFIX));
        String token = link.url().substring(STORAGE_PREFIX.length());

        mockMvc.perform(get("/api/v1/storage/" + token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/plain"))
                .andExpect(content().bytes(bytes));
    }

    private String login(String phone) throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/phone-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"password\":\"111111\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data").path("token").asText();
    }

    private JsonNode readPage(String token, long pageNum, long pageSize) throws Exception {
        String json = mockMvc.perform(get("/api/v1/notes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .param("pageNum", String.valueOf(pageNum))
                        .param("pageSize", String.valueOf(pageSize)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
