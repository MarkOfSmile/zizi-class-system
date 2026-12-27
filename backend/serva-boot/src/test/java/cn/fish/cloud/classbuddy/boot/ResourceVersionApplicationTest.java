package cn.fish.cloud.classbuddy.boot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 资源版本应用级测试：空库稳定，课本、课文与句子变化后版本随之变化。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResourceVersionApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String PHONE = "13800138071";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM cs_class_textbook");
        jdbcTemplate.update("DELETE FROM cs_lesson_sentence");
        jdbcTemplate.update("DELETE FROM cs_lesson");
        jdbcTemplate.update("DELETE FROM cs_textbook");
        jdbcTemplate.update("DELETE FROM cs_user");
    }

    @Test
    void shouldKeepVersionStableWhenContentDoesNotChange() throws Exception {
        String token = adminLogin();

        String first = version(token);
        String second = version(token);

        assertEquals(first, second);
        assertEquals(64, first.length());
        assertTrue(first.matches("[0-9a-f]{64}"));
    }

    @Test
    void shouldChangeVersionAfterTextbookLessonAndSentenceChanges() throws Exception {
        String token = adminLogin();
        String empty = version(token);

        long textbookId = createTextbook(token);
        String afterTextbook = version(token);
        assertNotEquals(empty, afterTextbook);

        JsonNode lesson = createLesson(token, textbookId, List.of("Hello.", "How are you?"));
        long lessonId = lesson.path("id").asLong();
        String afterLesson = version(token);
        assertNotEquals(afterTextbook, afterLesson);

        // 句子更新时间参与指纹；短暂等待保证时间戳可区分
        Thread.sleep(20);
        JsonNode sentences = lesson.path("sentences");
        ObjectNode update = objectMapper.createObjectNode();
        update.put("unitName", "Unit 1");
        update.put("title", "Hello edited");
        update.put("content", "Hello there. How are you?");
        ArrayNode updateSentences = update.putArray("sentences");
        updateSentences.addObject().put("id", sentences.get(0).path("id").asLong()).put("text", "Hello there.");
        updateSentences.addObject().put("id", sentences.get(1).path("id").asLong()).put("text", "How are you?");
        readData(putJson("/api/v1/admin/lessons/" + lessonId, token, update.toString()));

        String afterSentenceEdit = version(token);
        assertNotEquals(afterLesson, afterSentenceEdit);
    }

    private String version(String token) throws Exception {
        String json = mockMvc.perform(get("/api/v1/resources/version").header(AUTH, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data").path("version").asText();
    }

    private long createTextbook(String token) throws Exception {
        return readData(postJson("/api/v1/admin/textbooks", token, "{\"grade\":6,\"semester\":1}"))
                .path("id").asLong();
    }

    private JsonNode createLesson(String token, long textbookId, List<String> texts) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", "Unit 1");
        body.put("title", "Hello");
        body.put("content", String.join(" ", texts));
        ArrayNode sentences = body.putArray("sentences");
        texts.forEach(text -> sentences.addObject().put("text", text));
        return readData(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token, body.toString()));
    }

    private String adminLogin() throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/phone-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + PHONE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long userId = objectMapper.readTree(json).path("data").path("user").path("id").asLong();
        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1 WHERE id = ?", userId);
        return objectMapper.readTree(json).path("data").path("token").asText();
    }

    private ResultActions postJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(post(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(put(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode readData(ResultActions actions) throws Exception {
        String json = actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data");
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
