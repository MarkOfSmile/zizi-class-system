package cn.fish.cloud.classbuddy.boot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web 管理端应用级测试：固定账号鉴权、用户/班级管理、课本/课文/音频直传登记接口。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebAdminApplicationTest {

    private static final String ADMIN_USERNAME = "admin";

    private static final String ADMIN_PASSWORD = "local-test-pw-2026";

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String STORAGE_PREFIX = "/api/v1/storage/";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldEnforceWebAdminAuthentication() throws Exception {
        expectCode(postJson("/api/v1/web-admin/auth/login", null,
                Map.of("username", ADMIN_USERNAME, "password", "wrong")), "11005");
        expectCode(postJson("/api/v1/web-admin/auth/login", null, Map.of()), "11005");
        expectCode(getJson("/api/v1/web-admin/users", null), "303");

        String appToken = appLogin("13800138100");
        expectCode(getJson("/api/v1/web-admin/users", appToken), "303");

        String adminToken = adminLogin();
        JsonNode me = getJson("/api/v1/web-admin/auth/me", adminToken);
        assertEquals("200", me.path("code").asText());
        assertEquals(ADMIN_USERNAME, me.path("data").path("username").asText());
    }

    @Test
    void shouldManageUsersAndClasses() throws Exception {
        String adminToken = adminLogin();
        String teacherPhone = "13800138101";
        String studentPhone = "13800138102";
        String teacherToken = appLogin(teacherPhone);
        String studentToken = appLogin(studentPhone);

        JsonNode users = getJson("/api/v1/web-admin/users?keyword=" + teacherPhone + "&pageNum=1&pageSize=20",
                adminToken);
        assertEquals("200", users.path("code").asText());
        assertEquals(1, users.path("data").size());
        long teacherId = users.path("data").get(0).path("id").asLong();

        JsonNode setTeacher = putJson("/api/v1/web-admin/users/" + teacherId + "/teacher", adminToken,
                Map.of("teacher", true));
        assertTrue(setTeacher.path("data").path("teacher").asBoolean());

        JsonNode classNode = postJson("/api/v1/teacher/classes", teacherToken, Map.of("name", "管理测试班"));
        long classId = classNode.path("data").path("id").asLong();
        String inviteCode = classNode.path("data").path("inviteCode").asText();

        JsonNode join = postJson("/api/v1/classes/join", studentToken,
                Map.of("inviteCode", inviteCode, "displayName", "学生乙"));
        assertEquals("200", join.path("code").asText());

        String coTeacherPhone = "13800138104";
        appLogin(coTeacherPhone);
        JsonNode coTeacherUsers = getJson("/api/v1/web-admin/users?keyword=" + coTeacherPhone
                + "&pageNum=1&pageSize=20", adminToken);
        long coTeacherId = coTeacherUsers.path("data").get(0).path("id").asLong();
        assertEquals("200", putJson("/api/v1/web-admin/users/" + coTeacherId + "/teacher", adminToken,
                Map.of("teacher", true)).path("code").asText());
        JsonNode addedCoTeacher = postJson("/api/v1/teacher/classes/" + classId + "/members/by-phone",
                teacherToken, Map.of("phone", coTeacherPhone));
        assertEquals("200", addedCoTeacher.path("code").asText());
        assertEquals("teacher", addedCoTeacher.path("data").path("type").asText());
        JsonNode coTeacherAfterAdd = getJson("/api/v1/web-admin/users?keyword=" + coTeacherPhone
                + "&pageNum=1&pageSize=20", adminToken);
        assertEquals(1, coTeacherAfterAdd.path("data").get(0).path("teacherClassCount").asLong());
        expectCode(putJson("/api/v1/web-admin/users/" + coTeacherId + "/teacher", adminToken,
                Map.of("teacher", false)), "11007");

        JsonNode studentUsers = getJson("/api/v1/web-admin/users?keyword=" + studentPhone
                + "&pageNum=1&pageSize=20", adminToken);
        long studentId = studentUsers.path("data").get(0).path("id").asLong();
        assertEquals(1, studentUsers.path("data").get(0).path("studentClassCount").asLong());
        assertEquals("学生乙", studentUsers.path("data").get(0).path("memberNames").asText());
        JsonNode usersByMemberName = getJson("/api/v1/web-admin/users?keyword=学生乙&pageNum=1&pageSize=20",
                adminToken);
        assertEquals(1, usersByMemberName.path("data").size());
        assertEquals(studentPhone, usersByMemberName.path("data").get(0).path("phone").asText());

        JsonNode teacherDetail = getJson("/api/v1/web-admin/users/" + teacherId, adminToken);
        assertEquals("管理测试班", teacherDetail.path("data").path("teacherClassNames").get(0).asText());
        assertEquals(1, teacherDetail.path("data").path("teacherClassNames").size());
        assertEquals(0, teacherDetail.path("data").path("studentClassNames").size());
        JsonNode coTeacherDetail = getJson("/api/v1/web-admin/users/" + coTeacherId, adminToken);
        assertEquals("管理测试班", coTeacherDetail.path("data").path("teacherClassNames").get(0).asText());
        JsonNode studentDetail = getJson("/api/v1/web-admin/users/" + studentId, adminToken);
        assertEquals("管理测试班", studentDetail.path("data").path("studentClassNames").get(0).asText());
        assertEquals(1, studentDetail.path("data").path("studentClassNames").size());
        assertEquals(0, studentDetail.path("data").path("teacherClassNames").size());
        expectCode(getJson("/api/v1/web-admin/users/999999", adminToken), "11002");

        expectCode(putJson("/api/v1/web-admin/users/" + teacherId + "/teacher", adminToken,
                Map.of("teacher", false)), "11007");
        expectCode(deleteJson("/api/v1/web-admin/users/" + teacherId, adminToken), "11007");

        JsonNode classes = getJson("/api/v1/web-admin/classes?keyword=管理测试班&pageNum=1&pageSize=20",
                adminToken);
        assertEquals(1, classes.path("data").size());
        assertEquals(teacherPhone, classes.path("data").get(0).path("teacherPhone").asText());
        assertEquals(1, classes.path("data").get(0).path("memberCount").asLong());

        JsonNode detail = getJson("/api/v1/web-admin/classes/" + classId, adminToken);
        assertEquals(1, detail.path("data").path("members").size());
        assertEquals(studentPhone, detail.path("data").path("members").get(0).path("phone").asText());
        assertEquals(2, detail.path("data").path("teachers").size());
        assertEquals(coTeacherPhone, detail.path("data").path("teachers").get(1).path("phone").asText());
        assertEquals(false, detail.path("data").path("teachers").get(1).path("owner").asBoolean());

        JsonNode renamed = putJson("/api/v1/web-admin/classes/" + classId, adminToken,
                Map.of("name", "管理测试班改"));
        assertEquals("管理测试班改", renamed.path("data").path("name").asText());

        JsonNode regenerated = postJson("/api/v1/web-admin/classes/" + classId + "/invite-code", adminToken,
                Map.of());
        String newInviteCode = regenerated.path("data").path("inviteCode").asText();
        assertNotEquals(inviteCode, newInviteCode);
        expectCode(getJson("/api/v1/classes/join/preview?inviteCode=" + inviteCode, studentToken), "14006");
        assertEquals("200", getJson("/api/v1/classes/join/preview?inviteCode=" + newInviteCode,
                studentToken).path("code").asText());

        assertEquals("200", deleteJson("/api/v1/web-admin/users/" + studentId, adminToken).path("code").asText());
        assertEquals(0, getJson("/api/v1/web-admin/classes/" + classId, adminToken)
                .path("data").path("members").size());
        expectCode(appLoginRaw(studentPhone), "11006");

        assertEquals("200", deleteJson("/api/v1/web-admin/classes/" + classId, adminToken).path("code").asText());
        assertEquals(0, getJson("/api/v1/web-admin/classes?keyword=管理测试班&pageNum=1&pageSize=20",
                adminToken).path("data").size());

        assertEquals("200", putJson("/api/v1/web-admin/users/" + coTeacherId + "/teacher", adminToken,
                Map.of("teacher", false)).path("code").asText());
        JsonNode unsetTeacher = putJson("/api/v1/web-admin/users/" + teacherId + "/teacher", adminToken,
                Map.of("teacher", false));
        assertEquals(false, unsetTeacher.path("data").path("teacher").asBoolean());
        assertEquals("200", deleteJson("/api/v1/web-admin/users/" + teacherId, adminToken).path("code").asText());
        expectCode(appLoginRaw(teacherPhone), "11006");
    }

    @Test
    void shouldManageTextbooksLessonsAndAudioDirectUpload() throws Exception {
        String adminToken = adminLogin();

        JsonNode textbook = postJson("/api/v1/web-admin/textbooks", adminToken,
                Map.of("grade", 6, "semester", 2));
        assertEquals("200", textbook.path("code").asText());
        long textbookId = textbook.path("data").path("id").asLong();
        expectCode(postJson("/api/v1/web-admin/textbooks", adminToken,
                Map.of("grade", 6, "semester", 2)), "15002");

        ObjectNode lessonBody = objectMapper.createObjectNode();
        lessonBody.put("unitName", "Unit 1");
        lessonBody.put("title", "Hello");
        lessonBody.put("content", "Hello world. How are you?");
        ArrayNode sentences = lessonBody.putArray("sentences");
        sentences.addObject().put("text", "Hello world.");
        sentences.addObject().put("text", "How are you?");
        JsonNode lesson = postJson("/api/v1/web-admin/textbooks/" + textbookId + "/lessons", adminToken,
                lessonBody);
        assertEquals("200", lesson.path("code").asText());
        long lessonId = lesson.path("data").path("id").asLong();
        assertEquals(2, lesson.path("data").path("sentences").size());

        String firstSentenceId = lesson.path("data").path("sentences").get(0).path("id").asText();
        String secondSentenceId = lesson.path("data").path("sentences").get(1).path("id").asText();
        ObjectNode updateBody = objectMapper.createObjectNode();
        updateBody.put("unitName", "Unit 1");
        updateBody.put("title", "Hello 2");
        updateBody.put("content", "Hello world! How are you?");
        ArrayNode updatedSentences = updateBody.putArray("sentences");
        updatedSentences.addObject().put("id", firstSentenceId).put("text", "Hello world!");
        updatedSentences.addObject().put("id", secondSentenceId).put("text", "How are you?");
        JsonNode updated = putJson("/api/v1/web-admin/lessons/" + lessonId, adminToken, updateBody);
        assertEquals("Hello 2", updated.path("data").path("title").asText());

        byte[] wav = wavBytes();
        ObjectNode grantBody = objectMapper.createObjectNode();
        grantBody.put("fileName", "test.wav");
        grantBody.put("contentType", "audio/wav");
        grantBody.put("size", wav.length);
        JsonNode grant = postJson("/api/v1/web-admin/lessons/" + lessonId + "/audio/uploads", adminToken,
                grantBody).path("data");
        assertTrue(grant.path("url").asText().startsWith(STORAGE_PREFIX));
        assertEquals("PUT", grant.path("method").asText());
        mockMvc.perform(put(grant.path("url").asText())
                        .contentType(MediaType.parseMediaType("audio/wav")).content(wav))
                .andExpect(status().isOk());

        ObjectNode completeBody = objectMapper.createObjectNode()
                .put("uploadToken", grant.path("uploadToken").asText());
        JsonNode upload = postJson("/api/v1/web-admin/lessons/" + lessonId + "/audio/complete", adminToken,
                completeBody);
        assertEquals("200", upload.path("code").asText());
        assertEquals("test.wav", upload.path("data").path("audioFileName").asText());
        assertTrue(upload.path("data").has("estimatedCount"));
        String audioVersion = upload.path("data").path("audioVersion").asText();
        assertTrue(!audioVersion.isBlank());

        JsonNode link = getJson("/api/v1/web-admin/lessons/" + lessonId + "/audio", adminToken).path("data");
        assertEquals(audioVersion, link.path("audioVersion").asText());
        assertEquals("test.wav", link.path("fileName").asText());
        assertEquals("audio/wav", link.path("contentType").asText());
        assertEquals(wav.length, link.path("size").asLong());
        assertTrue(link.path("expiresAt").asLong() > System.currentTimeMillis());
        mockMvc.perform(get(link.path("url").asText()))
                .andExpect(status().isOk())
                .andExpect(content().bytes(wav));

        ObjectNode timings = objectMapper.createObjectNode();
        ArrayNode timingItems = timings.putArray("timings");
        timingItems.addObject().put("sentenceId", firstSentenceId).put("startMs", 0).put("endMs", 400);
        timingItems.addObject().put("sentenceId", secondSentenceId).put("startMs", 500).put("endMs", 900);
        JsonNode saved = putJson("/api/v1/web-admin/lessons/" + lessonId + "/audio/timings", adminToken,
                timings);
        assertEquals("200", saved.path("code").asText());
        assertTrue(saved.path("data").path("audioReady").asBoolean());

        assertEquals("200", postJson("/api/v1/web-admin/textbooks/" + textbookId + "/lessons", adminToken,
                lessonBody).path("code").asText());
        assertEquals("200", deleteJson("/api/v1/web-admin/lessons/" + lessonId, adminToken).path("code").asText());
        assertEquals("200", deleteJson("/api/v1/web-admin/textbooks/" + textbookId, adminToken)
                .path("code").asText());
        expectCode(getJson("/api/v1/web-admin/textbooks/" + textbookId, adminToken), "15001");
    }

    private String adminLogin() throws Exception {
        JsonNode login = postJson("/api/v1/web-admin/auth/login", null,
                Map.of("username", ADMIN_USERNAME, "password", ADMIN_PASSWORD));
        assertEquals("200", login.path("code").asText());
        return login.path("data").path("token").asText();
    }

    private String appLogin(String phone) throws Exception {
        JsonNode login = appLoginRaw(phone);
        assertEquals("200", login.path("code").asText());
        return login.path("data").path("token").asText();
    }

    private JsonNode appLoginRaw(String phone) throws Exception {
        return postJson("/api/v1/auth/phone-login", null, Map.of("phone", phone));
    }

    private JsonNode getJson(String url, String token) throws Exception {
        return perform(get(url), token);
    }

    private JsonNode postJson(String url, String token, Object body) throws Exception {
        return perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json(body)), token);
    }

    private JsonNode putJson(String url, String token, Object body) throws Exception {
        return perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json(body)), token);
    }

    private JsonNode deleteJson(String url, String token) throws Exception {
        return perform(delete(url), token);
    }

    private JsonNode perform(MockHttpServletRequestBuilder builder, String token) throws Exception {
        if (token != null) {
            builder.header(AUTH, "Bearer " + token);
        }
        MvcResult result = mockMvc.perform(builder)
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private String json(Object body) throws Exception {
        return body instanceof String text ? text : objectMapper.writeValueAsString(body);
    }

    private static void expectCode(JsonNode response, String code) {
        assertEquals(code, response.path("code").asText());
    }

    /**
     * 生成 1 秒 16kHz/16bit/单声道静音 WAV，避免依赖外部音频文件与转码工具。
     */
    private static byte[] wavBytes() {
        int sampleRate = 16000;
        int dataSize = sampleRate * 2;
        ByteBuffer buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        buffer.putInt(36 + dataSize);
        buffer.put("WAVE".getBytes(StandardCharsets.US_ASCII));
        buffer.put("fmt ".getBytes(StandardCharsets.US_ASCII));
        buffer.putInt(16);
        buffer.putShort((short) 1);
        buffer.putShort((short) 1);
        buffer.putInt(sampleRate);
        buffer.putInt(sampleRate * 2);
        buffer.putShort((short) 2);
        buffer.putShort((short) 16);
        buffer.put("data".getBytes(StandardCharsets.US_ASCII));
        buffer.putInt(dataSize);
        return buffer.array();
    }
}
