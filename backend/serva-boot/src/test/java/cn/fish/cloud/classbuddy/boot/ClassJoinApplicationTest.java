package cn.fish.cloud.classbuddy.boot;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 入班申请应用级测试：搜索班级、提交申请、老师查看申请人信息、同意/拒绝与级联清理。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClassJoinApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13800138201";

    private static final String CO_TEACHER_PHONE = "13800138202";

    private static final String STUDENT_PHONE = "13800138203";

    private static final String OTHER_STUDENT_PHONE = "13800138204";

    private static final String THIRD_STUDENT_PHONE = "13800138205";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        for (String table : List.of("cs_class_join_request", "cs_class_member", "cs_class_teacher",
                "cs_class", "cs_user")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    void shouldSearchApplyApproveAndRejectJoinRequest() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(STUDENT_PHONE);
        Login coTeacher = teacherLogin(CO_TEACHER_PHONE);
        JsonNode created = readData(postJson("/api/v1/teacher/classes", teacher.token(), "{\"name\":\"三年级一班\"}"));
        long classId = created.path("id").asLong();
        addTeacher(teacher.token(), classId, CO_TEACHER_PHONE);

        JsonNode results = readData(getWithToken("/api/v1/classes/search?keyword=三年级", student.token()));
        assertEquals(1, results.size());
        assertEquals(classId, results.get(0).path("id").asLong());
        assertEquals("三年级一班", results.get(0).path("name").asText());
        assertEquals("用户8201", results.get(0).path("teacherName").asText());
        assertEquals("0", results.get(0).path("memberCount").asText());
        assertEquals("0", results.get(0).path("joinedCount").asText());
        assertEquals("NONE", results.get(0).path("joinStatus").asText());
        assertEquals(0, readData(getWithToken("/api/v1/classes/search?keyword=", student.token())).size());

        expectCode(postJson("/api/v1/classes/join/apply", student.token(),
                objectMapper.createObjectNode().put("classId", classId).put("displayName", " ").toString()), "14009");
        expectCode(postJson("/api/v1/classes/join/apply", student.token(),
                objectMapper.createObjectNode().put("classId", 999999L).put("displayName", "小明").toString()), "14001");

        JsonNode applied = readData(postJson("/api/v1/classes/join/apply", student.token(),
                objectMapper.createObjectNode().put("classId", classId).put("displayName", "小明").toString()));
        long requestId = applied.path("id").asLong();
        assertEquals(0, applied.path("status").asInt());
        assertEquals("三年级一班", applied.path("className").asText());
        expectCode(postJson("/api/v1/classes/join/apply", student.token(),
                objectMapper.createObjectNode().put("classId", classId).put("displayName", "小明").toString()), "14016");

        assertEquals("PENDING", readData(getWithToken("/api/v1/classes/search?keyword=三年级",
                student.token())).get(0).path("joinStatus").asText());
        JsonNode myRequests = readData(getWithToken("/api/v1/classes/join/requests", student.token()));
        assertEquals(1, myRequests.size());
        assertEquals(classId, myRequests.get(0).path("classId").asLong());
        assertEquals("三年级一班", myRequests.get(0).path("className").asText());

        JsonNode detail = readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token()));
        assertEquals(1, detail.path("joinRequests").size());
        JsonNode pending = detail.path("joinRequests").get(0);
        assertEquals(requestId, pending.path("id").asLong());
        assertEquals("小明", pending.path("displayName").asText());
        assertEquals(STUDENT_PHONE, pending.path("phone").asText());
        assertFalse(pending.path("nickname").asText().isBlank());
        assertEquals(0, pending.path("status").asInt());

        JsonNode coDetail = readData(getWithToken("/api/v1/teacher/classes/" + classId, coTeacher.token()));
        assertEquals(1, coDetail.path("joinRequests").size());
        expectCode(postJson("/api/v1/teacher/classes/" + classId + "/join-requests/" + requestId
                + "/approve", coTeacher.token(), "{}"), "14001");

        JsonNode approved = readData(postJson("/api/v1/teacher/classes/" + classId + "/join-requests/"
                + requestId + "/approve", teacher.token(), "{}"));
        assertEquals(1, approved.path("status").asInt());
        JsonNode afterApprove = readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token()));
        assertEquals(0, afterApprove.path("joinRequests").size());
        assertEquals(1, afterApprove.path("members").size());
        assertEquals("小明", afterApprove.path("members").get(0).path("displayName").asText());
        assertTrue(afterApprove.path("members").get(0).path("joined").asBoolean());
        assertEquals("JOINED", readData(getWithToken("/api/v1/classes/search?keyword=三年级",
                student.token())).get(0).path("joinStatus").asText());
        assertEquals(1, readData(getWithToken("/api/v1/classes", student.token())).size());
        expectCode(postJson("/api/v1/teacher/classes/" + classId + "/join-requests/" + requestId
                + "/approve", teacher.token(), "{}"), "14017");

        Login other = login(OTHER_STUDENT_PHONE);
        JsonNode otherApplied = readData(postJson("/api/v1/classes/join/apply", other.token(),
                objectMapper.createObjectNode().put("classId", classId).put("displayName", "小红").toString()));
        long otherRequestId = otherApplied.path("id").asLong();
        JsonNode rejected = readData(postJson("/api/v1/teacher/classes/" + classId + "/join-requests/"
                + otherRequestId + "/reject", teacher.token(), "{}"));
        assertEquals(2, rejected.path("status").asInt());
        assertEquals(0, readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token()))
                .path("joinRequests").size());
        assertEquals("NONE", readData(getWithToken("/api/v1/classes/search?keyword=三年级",
                other.token())).get(0).path("joinStatus").asText());
        JsonNode reapplied = readData(postJson("/api/v1/classes/join/apply", other.token(),
                objectMapper.createObjectNode().put("classId", classId).put("displayName", "小红").toString()));
        assertEquals(0, reapplied.path("status").asInt());
    }

    @Test
    void shouldCleanPendingRequestWhenJoiningByInviteOrDeletingClass() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(OTHER_STUDENT_PHONE);
        JsonNode created = readData(postJson("/api/v1/teacher/classes", teacher.token(), "{\"name\":\"四年级二班\"}"));
        long classId = created.path("id").asLong();
        String inviteCode = created.path("inviteCode").asText();

        readData(postJson("/api/v1/classes/join/apply", student.token(),
                objectMapper.createObjectNode().put("classId", classId).put("displayName", "学生乙").toString()));
        assertEquals(1, readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token()))
                .path("joinRequests").size());
        assertEquals("200", readCode(postJson("/api/v1/classes/join", student.token(),
                objectMapper.createObjectNode().put("inviteCode", inviteCode).put("displayName", "学生乙").toString())));
        assertEquals(0, readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token()))
                .path("joinRequests").size());
        assertEquals(0, readData(getWithToken("/api/v1/classes/join/requests", student.token())).size());

        Login third = login(THIRD_STUDENT_PHONE);
        readData(postJson("/api/v1/classes/join/apply", third.token(),
                objectMapper.createObjectNode().put("classId", classId).put("displayName", "学生丙").toString()));
        assertEquals(1, readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token()))
                .path("joinRequests").size());
        assertEquals("200", readCode(mockMvc.perform(delete("/api/v1/teacher/classes/" + classId)
                .header(AUTH, bearer(teacher.token())))));
        Integer activeRequests = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cs_class_join_request WHERE class_id = ? AND deleted = 0",
                Integer.class, classId);
        assertEquals(0, activeRequests);
        assertEquals(0, readData(getWithToken("/api/v1/classes/search?keyword=四年级", third.token())).size());
    }

    private void addTeacher(String token, long classId, String phone) throws Exception {
        JsonNode data = readData(postJson("/api/v1/teacher/classes/" + classId + "/members/by-phone",
                token, objectMapper.createObjectNode().put("phone", phone).toString()));
        assertEquals("teacher", data.path("type").asText());
    }

    private ResultActions postJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(post(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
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

    private String readCode(ResultActions actions) throws Exception {
        String json = actions.andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("code").asText();
    }

    private void expectCode(ResultActions actions, String code) throws Exception {
        assertEquals(code, readCode(actions));
    }

    private Login login(String phone) throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/phone-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + phone + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode data = objectMapper.readTree(json).path("data");
        return new Login(data.path("user").path("id").asLong(), data.path("token").asText());
    }

    private Login teacherLogin(String phone) throws Exception {
        Login login = login(phone);
        jdbcTemplate.update("UPDATE cs_user SET is_teacher = 1 WHERE id = ?", login.userId());
        return login;
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private record Login(long userId, String token) {
    }
}
