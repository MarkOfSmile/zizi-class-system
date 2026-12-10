package cn.fish.cloud.classbuddy.boot;

import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 应用级冒烟测试：Spring 装配、JWT 鉴权、MyBatis 持久化、分页与笔记 CRUD。
 *
 * <p>使用 H2 内存库（PostgreSQL 兼容模式），不依赖外部数据库。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClassBuddyApplicationTest {

    private static final String PHONE = "13800138000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ServaFile servaFile;

    @Test
    void shouldLoginAndCrudNotes() throws Exception {
        String loginJson = mockMvc.perform(post("/api/v1/auth/phone-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + PHONE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.phone").value(PHONE))
                .andExpect(jsonPath("$.data.user.admin").value(false))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String token = objectMapper.readTree(loginJson).path("data").path("token").asText();

        String createJson = mockMvc.perform(post("/api/v1/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"第一条笔记\",\"content\":\"hello serva\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.title").value("第一条笔记"))
                .andExpect(jsonPath("$.data.id").isString())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String noteId = objectMapper.readTree(createJson).path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data[0].title").value("第一条笔记"))
                .andExpect(jsonPath("$.pageParam.total").value(1));

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.phone").value(PHONE))
                .andExpect(jsonPath("$.data.admin").value(false));

        mockMvc.perform(put("/api/v1/notes/" + noteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"已编辑\",\"content\":\"updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.title").value("已编辑"));

        mockMvc.perform(delete("/api/v1/notes/" + noteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"));

        mockMvc.perform(get("/api/v1/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageParam.total").value(0));

        uploadDownloadAndDeleteFile(token);
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("303"));
    }

    /**
     * 文件上传、下载、删除全链路。
     */
    private void uploadDownloadAndDeleteFile(String token) throws Exception {
        byte[] bytes = "hello serva".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "hello.txt", "text/plain", bytes);

        String uploadJson = mockMvc.perform(multipart("/api/v1/files")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.fileId").isNotEmpty())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String fileId = objectMapper.readTree(uploadJson).path("data").path("fileId").asText();
        assertTrue(servaFile.exists(fileId),
                "file not found: " + servaFile.getFile(fileId).getAbsolutePath());

        mockMvc.perform(get("/api/v1/files/" + fileId)
                        .param("filename", "hello.txt")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().bytes(bytes));

        mockMvc.perform(delete("/api/v1/files/" + fileId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"));
    }
}
