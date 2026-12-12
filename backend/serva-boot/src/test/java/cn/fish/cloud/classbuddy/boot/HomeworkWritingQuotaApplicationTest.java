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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 书写照片张数上限第二道校验：先批量申请 7 个上传凭证并各自直传，
 * 登记 6 张后第 7 张登记被拒，照片数保持 6。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HomeworkWritingQuotaApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13900000011";

    private static final String STUDENT_PHONE = "13900000012";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM cs_homework_writing_photo");
        jdbcTemplate.update("DELETE FROM cs_homework_writing");
        jdbcTemplate.update("DELETE FROM cs_homework_sentence_result");
        jdbcTemplate.update("DELETE FROM cs_homework_listen_progress");
        jdbcTemplate.update("DELETE FROM cs_homework_task_status");
        jdbcTemplate.update("DELETE FROM cs_homework_lesson");
        jdbcTemplate.update("DELETE FROM cs_homework_class");
        jdbcTemplate.update("DELETE FROM cs_homework");
        jdbcTemplate.update("DELETE FROM cs_class_member");
        jdbcTemplate.update("DELETE FROM cs_class_teacher");
        jdbcTemplate.update("DELETE FROM cs_class");
        jdbcTemplate.update("DELETE FROM cs_lesson_sentence");
        jdbcTemplate.update("DELETE FROM cs_lesson");
        jdbcTemplate.update("DELETE FROM cs_textbook");
        jdbcTemplate.update("DELETE FROM cs_user");
    }

    @Test
    void shouldRejectSeventhPhotoAtRegistrationAfterSixCompleted() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(STUDENT_PHONE);
        long lessonId = createLesson(teacher.token);
        long classId = createClass(teacher.token);
        joinClass(teacher.token, student.token, classId);
        long homeworkId = publish(teacher.token, classId, lessonId);

        // 先申请 7 个凭证，此时尚未登记任何照片，申请阶段全部通过
        List<String> uploadTokens = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            JsonNode grant = readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photo-uploads",
                    student.token, photoBody("quota-" + i + ".png", png().length)));
            uploadTokens.add(grant.path("uploadToken").asText());
            mockMvc.perform(put(grant.path("url").asText())
                            .contentType(MediaType.parseMediaType("image/png")).content(png()))
                    .andExpect(status().isOk());
        }

        for (int i = 0; i < 6; i++) {
            JsonNode writing = completePhoto(student.token, homeworkId, uploadTokens.get(i));
            assertEquals(i + 1, writing.path("photos").size());
        }

        String rejectedJson = postJson("/api/v1/homeworks/" + homeworkId + "/writing/photos", student.token,
                objectMapper.createObjectNode().put("uploadToken", uploadTokens.get(6)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode rejected = objectMapper.readTree(rejectedJson);
        assertEquals("16008", rejected.path("code").asText());
        assertTrue(rejected.path("message").asText().contains("最多上传 6 张照片"));

        JsonNode writing = readData(getWithToken("/api/v1/homeworks/" + homeworkId + "/writing", student.token));
        assertEquals(6, writing.path("photos").size());
    }

    @Test
    void shouldClearGradeWhenPhotoReplacedAfterPassed() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(STUDENT_PHONE);
        long lessonId = createLesson(teacher.token);
        long classId = createClass(teacher.token);
        joinClass(teacher.token, student.token, classId);
        long homeworkId = publish(teacher.token, classId, lessonId);

        uploadPhoto(student.token, homeworkId, "first.png");
        long memberId = memberId(teacher.token, classId, student.userId());
        readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/submit", student.token, null));
        readData(putJson("/api/v1/teacher/homeworks/" + homeworkId + "/members/" + memberId + "/writing/grade",
                teacher.token, objectMapper.createObjectNode().put("passed", true)));

        JsonNode passed = readData(getWithToken("/api/v1/homeworks/" + homeworkId + "/writing", student.token));
        assertEquals(2, passed.path("status").asInt());

        uploadPhoto(student.token, homeworkId, "second.png");

        JsonNode pending = readData(getWithToken("/api/v1/homeworks/" + homeworkId + "/writing", student.token));
        assertEquals(1, pending.path("status").asInt());
        assertEquals(2, pending.path("photos").size());
        Integer graded = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cs_homework_writing WHERE homework_id = ? AND user_id = ? "
                        + "AND (graded_at IS NOT NULL OR graded_by IS NOT NULL)",
                Integer.class, homeworkId, student.userId());
        assertEquals(0, graded);
    }

    private void uploadPhoto(String token, long homeworkId, String fileName) throws Exception {
        JsonNode grant = readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photo-uploads", token,
                photoBody(fileName, png().length)));
        mockMvc.perform(put(grant.path("url").asText())
                        .contentType(MediaType.parseMediaType("image/png")).content(png()))
                .andExpect(status().isOk());
        completePhoto(token, homeworkId, grant.path("uploadToken").asText());
    }

    private long memberId(String teacherToken, long classId, long userId) throws Exception {
        for (JsonNode member : readData(getWithToken("/api/v1/teacher/classes/" + classId, teacherToken))
                .path("members")) {
            if (member.path("userId").asLong() == userId) {
                return member.path("id").asLong();
            }
        }
        throw new IllegalStateException("学生成员不存在");
    }

    private ResultActions putJson(String path, String token, Object body) throws Exception {
        return mockMvc.perform(put(path).header(AUTH, bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private JsonNode completePhoto(String token, long homeworkId, String uploadToken) throws Exception {
        return readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photos", token,
                objectMapper.createObjectNode().put("uploadToken", uploadToken)));
    }

    private String photoBody(String fileName, long size) {
        return objectMapper.createObjectNode()
                .put("fileName", fileName)
                .put("contentType", "image/png")
                .put("size", size)
                .toString();
    }

    private long createLesson(String token) throws Exception {
        long textbookId = readData(postJson("/api/v1/admin/textbooks", token,
                objectMapper.createObjectNode().put("grade", 6).put("semester", 1))).path("id").asLong();
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", "Unit 1");
        body.put("title", "Quota");
        body.put("content", "I like apples.");
        ArrayNode sentences = body.putArray("sentences");
        sentences.addObject().put("text", "I like apples.");
        return readData(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token, body))
                .path("id").asLong();
    }

    private long createClass(String token) throws Exception {
        return readData(postJson("/api/v1/teacher/classes", token,
                objectMapper.createObjectNode().put("name", "书写上限班"))).path("id").asLong();
    }

    private void joinClass(String teacherToken, String studentToken, long classId) throws Exception {
        String inviteCode = readData(getWithToken("/api/v1/teacher/classes/" + classId, teacherToken))
                .path("inviteCode").asText();
        readData(postJson("/api/v1/classes/join", studentToken,
                objectMapper.createObjectNode().put("inviteCode", inviteCode).put("displayName", "小明")));
    }

    private long publish(String token, long classId, long lessonId) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.putArray("classIds").add(classId);
        body.putArray("lessons").addObject().put("lessonId", lessonId);
        body.put("writingRequirement", "抄写单词");
        body.put("dueAt", LocalDateTime.now().plusDays(3).withNano(0).toString());
        return readData(postJson("/api/v1/teacher/homeworks", token, body)).path("id").asLong();
    }

    private ResultActions postJson(String path, String token, Object body) throws Exception {
        var request = post(path).header(AUTH, bearer(token));
        return mockMvc.perform(body == null ? request : request.contentType(MediaType.APPLICATION_JSON)
                .content(body instanceof String text ? text : objectMapper.writeValueAsString(body)));
    }

    private ResultActions getWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(AUTH, bearer(token)));
    }

    private JsonNode readData(ResultActions actions) throws Exception {
        String json = actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data");
    }

    private Login login(String phone) throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/phone-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\",\"password\":\"111111\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode data = objectMapper.readTree(json).path("data");
        return new Login(data.path("user").path("id").asLong(), data.path("token").asText());
    }

    private Login teacherLogin(String phone) throws Exception {
        Login login = login(phone);
        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1, is_teacher = 1 WHERE id = ?", login.userId());
        return login;
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static byte[] png() {
        return new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    }

    private record Login(long userId, String token) {
    }
}
