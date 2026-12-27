package cn.fish.cloud.classbuddy.boot;

import cn.fish.cloud.classbuddy.webadmin.auth.WebAdminAuthProperties;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 教材库驱动的发布作业应用级测试：按班级已导入课本过滤课文、课本/单元/页面层级字段、
 * 课文内容映射为整页板块并发布快照。
 */
@SpringBootTest(properties = "serva.lesson-content.provider=textbook")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TextbookAssignmentApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13800138501";

    private static final String OTHER_TEACHER_PHONE = "13800138502";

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
        for (String table : List.of(
                "cs_assignment_week_row", "cs_assignment_week_summary", "cs_assignment_tag",
                "cs_assignment_other_file", "cs_assignment_other", "cs_assignment_recording",
                "cs_assignment_section", "cs_assignment_class", "cs_assignment",
                "cs_class_textbook", "cs_class_join_request", "cs_class_member", "cs_class_teacher",
                "cs_class", "cs_reading_record", "cs_lesson_sentence", "cs_lesson",
                "cs_textbook", "cs_note", "cs_user")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    void shouldListTextbookLessonsFilteredByClassTextbooksAndPublish() throws Exception {
        String adminToken = adminLogin();
        Login teacher = teacherLogin(TEACHER_PHONE);
        long classId = createClass(teacher.token(), "四年级一班");
        Login otherTeacher = teacherLogin(OTHER_TEACHER_PHONE);
        long otherClassId = createClass(otherTeacher.token(), "别人的班");

        long grade4Vol1 = createTextbook(adminToken, 4, 1);
        long grade4Vol2 = createTextbook(adminToken, 4, 2);
        long ready = createLesson(adminToken, grade4Vol1, "Unit 1 Helping at home", "Ready",
                List.of("Good morning!", "How are you?"));
        long partA = createLesson(adminToken, grade4Vol1, "Unit 1 Helping at home", "Part A",
                List.of("Hello, I am Amy.", "Nice to meet you."));
        long unit2 = createLesson(adminToken, grade4Vol1, "Unit 2 My friends", "Part A",
                List.of("Who is your friend?"));
        long vol2Lesson = createLesson(adminToken, grade4Vol2, "Unit 1", "Class rules",
                List.of("Listen to the teacher."));

        // 班级未导入课本时无可选课文
        JsonNode none = readData(getJson("/api/v1/teacher/homeworks/lessons?classIds=" + classId,
                teacher.token()));
        assertEquals(0, none.size());
        // 未不带班级时返回全部教材库课文
        JsonNode allLessons = readData(getJson("/api/v1/teacher/homeworks/lessons", teacher.token()));
        assertEquals(4, allLessons.size());
        assertEquals(4, allLessons.get(0).path("grade").asInt());
        assertEquals(1, allLessons.get(0).path("semester").asInt());
        assertEquals("Unit 1 Helping at home", allLessons.get(0).path("unitName").asText());
        assertEquals(1, allLessons.get(0).path("unitSort").asInt());

        // 非本人创建的班级返回 14001
        expectCode(getJson("/api/v1/teacher/homeworks/lessons?classIds=" + otherClassId, teacher.token()),
                "14001");

        // 导入四年级上册后只返回该册课文
        readData(postJson("/api/v1/web-admin/classes/" + classId + "/textbooks", adminToken,
                Map.of("textbookIds", List.of(grade4Vol1))));
        JsonNode filtered = readData(getJson("/api/v1/teacher/homeworks/lessons?classIds=" + classId,
                teacher.token()));
        assertEquals(3, filtered.size());
        for (JsonNode item : filtered) {
            assertEquals(grade4Vol1, item.path("textbookId").asLong());
            assertEquals("四年级上册", item.path("textbookName").asText());
            assertEquals(4, item.path("grade").asInt());
            assertEquals(1, item.path("semester").asInt());
            assertEquals(1, item.path("pageCount").asInt());
            assertEquals(1, item.path("sectionCount").asInt());
        }
        assertEquals(ready, filtered.get(0).path("lessonId").asLong());
        assertEquals(partA, filtered.get(1).path("lessonId").asLong());
        assertEquals(unit2, filtered.get(2).path("lessonId").asLong());
        assertEquals("Ready", filtered.get(0).path("lessonTitle").asText());
        assertEquals("Part A", filtered.get(1).path("lessonTitle").asText());

        // 课文内容映射为整页板块：Ready 为 R，Part A 为 A，句子与页码来自教材库
        JsonNode readyContent = readData(getJson("/api/v1/teacher/homeworks/lessons/" + ready,
                teacher.token()));
        assertEquals(1, readyContent.path("pages").size());
        assertEquals(1, readyContent.path("pages").get(0).path("pageNo").asInt());
        JsonNode readySection = readyContent.path("pages").get(0).path("sections").get(0);
        assertEquals("R", readySection.path("sectionCode").asText());
        assertEquals("Ready", readySection.path("sectionTitle").asText());
        assertEquals(0D, readySection.path("boxX").asDouble());
        assertEquals(0D, readySection.path("boxY").asDouble());
        assertEquals(1D, readySection.path("boxW").asDouble());
        assertEquals(1D, readySection.path("boxH").asDouble());
        assertEquals("Good morning! How are you?", readySection.path("text").asText());
        assertEquals(2, readySection.path("sentences").size());
        assertEquals("Good morning!", readySection.path("sentences").get(0).path("text").asText());
        assertFalse(readySection.path("hasAudio").asBoolean());
        assertTrue(readySection.path("pageImageUrl").isNull());

        JsonNode partAContent = readData(getJson("/api/v1/teacher/homeworks/lessons/" + partA,
                teacher.token()));
        assertEquals(2, partAContent.path("pages").get(0).path("pageNo").asInt());
        JsonNode partASection = partAContent.path("pages").get(0).path("sections").get(0);
        assertEquals("A", partASection.path("sectionCode").asText());
        assertEquals(partA, partASection.path("sourceSectionId").asLong());
        assertEquals(partA, partASection.path("sourcePageId").asLong());
        assertEquals(partA, partASection.path("sourceLessonId").asLong());

        // 同单元两篇课文可一起发布；页序取课文在课本内顺序
        ObjectNode body = publishBody(classId,
                List.of(section(ready, readySection, true, false),
                        section(partA, partASection, false, true)));
        JsonNode published = readData(postJson("/api/v1/teacher/homeworks", teacher.token(),
                body.toString()));
        assertEquals(2, published.path("sections").size());
        assertEquals(2, published.path("lessons").size());
        assertEquals("Ready", published.path("lessons").get(0).path("lessonTitle").asText());
        assertEquals("Part A", published.path("lessons").get(1).path("lessonTitle").asText());
        assertEquals(1, published.path("sections").get(0).path("pageNo").asInt());
        assertEquals(2, published.path("sections").get(1).path("pageNo").asInt());
        assertEquals("Good morning! How are you?",
                published.path("sections").get(0).path("text").asText());
        assertTrue(published.path("sections").get(0).path("readEnabled").asBoolean());
        assertTrue(published.path("sections").get(1).path("reciteEnabled").asBoolean());
        assertTrue(published.path("sections").get(0).path("pageImageUrl").isNull());
        assertTrue(published.path("sections").get(0).path("audioUrl").isNull());

        // 再导入下册后可选课文包含下册内容
        readData(postJson("/api/v1/web-admin/classes/" + classId + "/textbooks", adminToken,
                Map.of("textbookIds", List.of(grade4Vol2))));
        JsonNode withVol2 = readData(getJson("/api/v1/teacher/homeworks/lessons?classIds=" + classId,
                teacher.token()));
        assertEquals(4, withVol2.size());
        assertEquals(vol2Lesson, withVol2.get(3).path("lessonId").asLong());
        assertEquals(2, withVol2.get(3).path("semester").asInt());
    }

    private long createTextbook(String token, int grade, int semester) throws Exception {
        return readData(postJson("/api/v1/web-admin/textbooks", token,
                Map.of("grade", grade, "semester", semester))).path("id").asLong();
    }

    private long createLesson(String token, long textbookId, String unitName, String title,
                              List<String> sentences) throws Exception {
        List<Map<String, String>> sentenceRows = new ArrayList<>();
        for (String sentence : sentences) {
            sentenceRows.add(Map.of("text", sentence));
        }
        JsonNode data = readData(postJson("/api/v1/web-admin/textbooks/" + textbookId + "/lessons", token,
                Map.of("unitName", unitName, "title", title,
                        "content", String.join(" ", sentences), "sentences", sentenceRows)));
        return data.path("id").asLong();
    }

    private ObjectNode section(long lessonId, JsonNode section, boolean read, boolean recite) {
        ObjectNode item = objectMapper.createObjectNode();
        item.put("lessonId", lessonId);
        item.put("pageId", section.path("sourcePageId").asLong());
        item.put("sectionId", section.path("sourceSectionId").asLong());
        item.put("read", read);
        item.put("recite", recite);
        return item;
    }

    private ObjectNode publishBody(long classId, List<ObjectNode> sections) {
        ObjectNode body = objectMapper.createObjectNode();
        body.putArray("classIds").add(classId);
        ArrayNode array = body.putArray("sections");
        sections.forEach(array::add);
        body.put("readScoreLine", 80);
        body.put("readValidCount", 1);
        body.put("reciteScoreLine", 80);
        body.putArray("otherTags");
        body.put("otherDescription", "");
        body.put("dueAt", LocalDateTime.now().plusDays(3).toString());
        return body;
    }

    private long createClass(String token, String name) throws Exception {
        return readData(postJson("/api/v1/teacher/classes", token,
                objectMapper.createObjectNode().put("name", name).toString())).path("id").asLong();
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
