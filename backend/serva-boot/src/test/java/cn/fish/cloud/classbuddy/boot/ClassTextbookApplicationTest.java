package cn.fish.cloud.classbuddy.boot;

import cn.fish.cloud.classbuddy.webadmin.auth.WebAdminAuthProperties;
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
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 班级课本应用级测试：管理端导入/移除课本、班级详情展示、教师/学生查询与级联清理。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClassTextbookApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13800138401";

    private static final String STUDENT_PHONE = "13800138402";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private WebAdminAuthProperties webAdminAuthProperties;

    @BeforeEach
    void cleanUp() {
        for (String table : List.of("cs_assignment_week_row", "cs_assignment_week_summary",
                "cs_assignment_tag", "cs_assignment_other_file", "cs_assignment_other",
                "cs_assignment_recording", "cs_assignment_section", "cs_assignment_class",
                "cs_assignment", "cs_class_textbook", "cs_class_join_request", "cs_class_member",
                "cs_class_teacher", "cs_class", "cs_lesson_sentence", "cs_lesson",
                "cs_textbook", "cs_note", "cs_user")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    void shouldImportAndRemoveClassTextbooks() throws Exception {
        String adminToken = adminLogin();
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(STUDENT_PHONE);

        JsonNode created = readData(postJson("/api/v1/teacher/classes", teacher.token(),
                "{\"name\":\"课本导入测试班\"}"));
        long classId = created.path("id").asLong();
        String inviteCode = created.path("inviteCode").asText();

        long textbook1 = createTextbook(adminToken, 4, 1);
        long textbook2 = createTextbook(adminToken, 6, 1);
        createLesson(adminToken, textbook1, "Unit 1", "Hello", "Hello world.");

        assertEquals(0, readData(getJson("/api/v1/web-admin/classes/" + classId, adminToken))
                .path("textbooks").size());
        String versionBefore = resourceVersion(student.token());

        JsonNode imported = readData(postJson("/api/v1/web-admin/classes/" + classId + "/textbooks",
                adminToken, Map.of("textbookIds", List.of(textbook1, textbook2))));
        assertEquals(2, imported.size());
        assertEquals(textbook1, imported.get(0).path("id").asLong());
        assertEquals("四年级上册", imported.get(0).path("name").asText());
        assertEquals(4, imported.get(0).path("grade").asInt());
        assertEquals(1, imported.get(0).path("semester").asInt());
        assertEquals(1, imported.get(0).path("unitCount").asInt());
        assertEquals(1, imported.get(0).path("lessonCount").asInt());
        assertFalse(imported.get(0).path("importedAt").asText().isBlank());
        assertEquals(textbook2, imported.get(1).path("id").asLong());
        assertEquals(0, imported.get(1).path("lessonCount").asInt());

        assertEquals(2, readData(postJson("/api/v1/web-admin/classes/" + classId + "/textbooks",
                adminToken, Map.of("textbookIds", List.of(textbook1)))).size());
        expectCode(postJson("/api/v1/web-admin/classes/" + classId + "/textbooks",
                adminToken, Map.of("textbookIds", List.of())), "14018");
        expectCode(postJson("/api/v1/web-admin/classes/" + classId + "/textbooks",
                adminToken, Map.of("textbookIds", List.of(999999L))), "15001");

        String versionAfterImport = resourceVersion(student.token());
        assertNotEquals(versionBefore, versionAfterImport);

        JsonNode adminDetail = readData(getJson("/api/v1/web-admin/classes/" + classId, adminToken));
        assertEquals(2, adminDetail.path("textbooks").size());
        JsonNode teacherDetail = readData(getJson("/api/v1/teacher/classes/" + classId, teacher.token()));
        assertEquals(2, teacherDetail.path("textbooks").size());
        assertEquals("四年级上册", teacherDetail.path("textbooks").get(0).path("name").asText());
        assertEquals(0, readData(getJson("/api/v1/classes/textbooks", student.token())).size());

        assertEquals("200", readCode(postJson("/api/v1/classes/join", student.token(),
                objectMapper.createObjectNode().put("inviteCode", inviteCode).put("displayName", "学生甲")
                        .toString())));
        assertEquals(2, readData(getJson("/api/v1/classes/textbooks", student.token())).size());
        assertEquals(1, readData(getJson("/api/v1/classes/textbooks?grade=4", student.token())).size());
        assertEquals(1, readData(getJson("/api/v1/classes/textbooks?grade=6", student.token())).size());
        assertEquals(0, readData(getJson("/api/v1/classes/textbooks?grade=3", student.token())).size());
        expectCode(getJson("/api/v1/classes/textbooks?grade=7", student.token()), "15003");

        assertEquals("200", readCode(deleteJson("/api/v1/web-admin/classes/" + classId + "/textbooks/"
                + textbook2, adminToken)));
        assertEquals(1, readData(getJson("/api/v1/web-admin/classes/" + classId, adminToken))
                .path("textbooks").size());
        assertEquals(1, readData(getJson("/api/v1/teacher/classes/" + classId, teacher.token()))
                .path("textbooks").size());
        assertEquals(1, readData(getJson("/api/v1/classes/textbooks", student.token())).size());
        assertNotEquals(versionAfterImport, resourceVersion(student.token()));

        assertEquals("200", readCode(deleteJson("/api/v1/web-admin/textbooks/" + textbook1, adminToken)));
        assertEquals(0, readData(getJson("/api/v1/web-admin/classes/" + classId, adminToken))
                .path("textbooks").size());
        assertEquals(0, readData(getJson("/api/v1/classes/textbooks", student.token())).size());
        assertEquals(0, countActiveRelations(classId));

        long textbook3 = createTextbook(adminToken, 1, 1);
        assertEquals(1, readData(postJson("/api/v1/web-admin/classes/" + classId + "/textbooks",
                adminToken, Map.of("textbookIds", List.of(textbook3)))).size());
        assertEquals("200", readCode(deleteJson("/api/v1/web-admin/classes/" + classId, adminToken)));
        assertEquals(0, countActiveRelations(classId));
        assertTrue(countDeletedRelations(classId) > 0);
    }

    private long createTextbook(String token, int grade, int semester) throws Exception {
        return readData(postJson("/api/v1/web-admin/textbooks", token,
                Map.of("grade", grade, "semester", semester))).path("id").asLong();
    }

    private void createLesson(String token, long textbookId, String unitName, String title,
                              String sentence) throws Exception {
        readData(postJson("/api/v1/web-admin/textbooks/" + textbookId + "/lessons", token,
                Map.of("unitName", unitName, "title", title, "content", sentence,
                        "sentences", List.of(Map.of("text", sentence)))));
    }

    private String resourceVersion(String token) throws Exception {
        return readData(getJson("/api/v1/resources/version", token)).path("version").asText();
    }

    private int countActiveRelations(long classId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cs_class_textbook WHERE class_id = ? AND deleted = 0",
                Integer.class, classId);
        return count == null ? 0 : count;
    }

    private int countDeletedRelations(long classId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cs_class_textbook WHERE class_id = ? AND deleted = 1",
                Integer.class, classId);
        return count == null ? 0 : count;
    }

    private String adminLogin() throws Exception {
        JsonNode login = readData(postJson("/api/v1/web-admin/auth/login", null,
                Map.of("username", webAdminAuthProperties.getUsername(),
                        "password", webAdminAuthProperties.getPassword())));
        return login.path("token").asText();
    }

    private ResultActions postJson(String path, String token, Object body) throws Exception {
        return mockMvc.perform(post(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private ResultActions getJson(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(AUTH, bearer(token)));
    }

    private ResultActions deleteJson(String path, String token) throws Exception {
        return mockMvc.perform(delete(path).header(AUTH, bearer(token)));
    }

    private String json(Object value) throws Exception {
        return value instanceof String text ? text : objectMapper.writeValueAsString(value);
    }

    private JsonNode readData(ResultActions actions) throws Exception {
        String json = actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data");
    }

    private String readCode(ResultActions actions) throws Exception {
        String json = actions.andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("code").asText();
    }

    private void expectCode(ResultActions actions, String code) throws Exception {
        assertEquals(code, readCode(actions));
    }

    private Login login(String phone) throws Exception {
        JsonNode data = readData(postJson("/api/v1/auth/phone-login", null,
                "{\"phone\":\"" + phone + "\"}"));
        return new Login(data.path("user").path("id").asLong(), data.path("token").asText());
    }

    private Login teacherLogin(String phone) throws Exception {
        Login login = login(phone);
        jdbcTemplate.update("UPDATE cs_user SET is_teacher = 1 WHERE id = ?", login.userId());
        return login;
    }

    private static String bearer(String token) {
        return token == null ? "" : "Bearer " + token;
    }

    private record Login(long userId, String token) {
    }
}
