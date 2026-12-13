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
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 周汇总与班级作业联动测试：按自然周统计读/背、未完成状态、完成后的更新与定稿后不覆盖。
 *
 * <p>通过测试触发接口生成指定周；作业发布时间与成员加入时间由 JDBC 调整到目标周，
 * 保持「作业对成员可见」的业务前提。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WeeklySummaryAssignmentTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13800138051";

    private static final String STUDENT_PHONE = "13800138052";

    private static final long LESSON_ID = 1001L;

    private static final long PAGE_FOUR_ID = 2004L;

    private static final long SECTION_A = 3001L;

    private static final long SECTION_B = 3002L;

    private static final ZoneId SUMMARY_ZONE = ZoneId.of("Asia/Shanghai");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        for (String table : List.of(
                "cs_assignment_week_row", "cs_assignment_week_summary", "cs_assignment_tag",
                "cs_assignment_other_file", "cs_assignment_other", "cs_assignment_recording",
                "cs_assignment_section", "cs_assignment_class", "cs_assignment",
                "cs_class_member", "cs_class_teacher", "cs_class", "cs_reading_record",
                "cs_lesson_sentence", "cs_lesson", "cs_textbook", "cs_note", "cs_user")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    void shouldGenerateWeeklySummaryFromAssignmentProgress() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        long classId = createClass(teacher.token(), "三年级一班");
        Login student = login(STUDENT_PHONE);
        long memberId = addStudent(teacher.token(), classId, STUDENT_PHONE, "小红");
        JsonNode published = publish(classId, teacher.token());
        long assignmentId = published.path("id").asLong();

        LocalDate weekStart = LocalDate.now(SUMMARY_ZONE)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        jdbcTemplate.update("UPDATE cs_assignment SET published_at = ? WHERE id = ?",
                Timestamp.valueOf(weekStart.atTime(10, 0)), assignmentId);
        jdbcTemplate.update("UPDATE cs_class_member SET joined_at = ? WHERE id = ?",
                Timestamp.valueOf(weekStart.atStartOfDay()), memberId);

        assertEquals(1, trigger(teacher.token(), weekStart, false, classId).asInt());

        JsonNode page = readPage("/api/v1/teacher/classes/" + classId
                + "/weekly-summaries?pageNum=1&pageSize=20", teacher.token());
        assertEquals(1, page.path("pageParam").path("total").asInt());
        assertEquals(1, page.path("data").size());
        JsonNode summary = page.path("data").get(0);
        long summaryId = summary.path("id").asLong();
        assertEquals(weekStart.toString(), summary.path("weekStart").asText());
        assertEquals(weekStart.plusDays(6).toString(), summary.path("weekEnd").asText());
        assertEquals(1, summary.path("lessonNames").size());
        assertEquals("Lesson 1", summary.path("lessonNames").get(0).asText());

        JsonNode detail = readSummaryDetail(teacher.token(), summaryId);
        assertEquals(1, detail.path("rows").size());
        JsonNode row = rowOf(detail, memberId);
        assertEquals("小红", row.path("displayName").asText());
        assertEquals(2, row.path("listenStatus").asInt());
        assertEquals(0, row.path("readStatus").asInt());
        assertEquals(0, row.path("reciteStatus").asInt());

        submitRecording(student.token(), assignmentId, snapshotSectionId(published, SECTION_A), 1, 85);
        submitRecording(student.token(), assignmentId, snapshotSectionId(published, SECTION_B), 2, 85);
        assertEquals(1, trigger(teacher.token(), weekStart, false, classId).asInt());

        JsonNode updated = readSummaryDetail(teacher.token(), summaryId);
        JsonNode updatedRow = rowOf(updated, memberId);
        assertEquals(2, updatedRow.path("listenStatus").asInt());
        assertEquals(1, updatedRow.path("readStatus").asInt());
        assertEquals(1, updatedRow.path("reciteStatus").asInt());

        JsonNode studentDetail = readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId
                + "/members/" + memberId, teacher.token()));
        assertEquals(2, studentDetail.path("listenStatus").asInt());
        assertEquals(1, studentDetail.path("readStatus").asInt());
        assertEquals(1, studentDetail.path("reciteStatus").asInt());
        assertEquals(1, studentDetail.path("assignments").size());
        JsonNode assignmentDetail = studentDetail.path("assignments").get(0);
        assertEquals(assignmentId, assignmentDetail.path("assignmentId").asLong());
        assertEquals(1, assignmentDetail.path("readStatus").asInt());
        assertEquals(1, assignmentDetail.path("reciteStatus").asInt());
        assertEquals(1, assignmentDetail.path("readDone").asInt());
        assertEquals(1, assignmentDetail.path("readTotal").asInt());
        assertEquals(1, assignmentDetail.path("reciteDone").asInt());
        assertEquals(1, assignmentDetail.path("reciteTotal").asInt());

        Integer readReciteColumns = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns"
                        + " WHERE LOWER(table_name) = 'cs_assignment_week_row'"
                        + " AND LOWER(column_name) IN ('read_status', 'recite_status')", Integer.class);
        Integer listenColumns = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns"
                        + " WHERE LOWER(table_name) = 'cs_assignment_week_row'"
                        + " AND LOWER(column_name) = 'listen_status'", Integer.class);
        assertEquals(2, readReciteColumns);
        assertEquals(0, listenColumns);

        String snapshot = jdbcTemplate.queryForObject(
                "SELECT detail_snapshot FROM cs_assignment_week_row WHERE summary_id = ? AND member_id = ? AND deleted = 0",
                String.class, summaryId, memberId);
        assertTrue(snapshot.contains("\"assignments\""));
        assertTrue(snapshot.contains(String.valueOf(assignmentId)));

        assertEquals(1, trigger(teacher.token(), weekStart, true, classId).asInt());
        JsonNode finalized = readSummaryDetail(teacher.token(), summaryId);
        assertEquals(1, finalized.path("status").asInt());
        assertFalse(finalized.path("finalizedAt").isNull());

        jdbcTemplate.update("DELETE FROM cs_assignment_recording WHERE assignment_id = ?", assignmentId);
        assertEquals(0, trigger(teacher.token(), weekStart, false, classId).asInt());
        JsonNode unchanged = readSummaryDetail(teacher.token(), summaryId);
        JsonNode unchangedRow = rowOf(unchanged, memberId);
        assertEquals(1, unchangedRow.path("readStatus").asInt());
        assertEquals(1, unchangedRow.path("reciteStatus").asInt());
    }

    private JsonNode trigger(String token, LocalDate weekStart, boolean finalize, long classId) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("weekStart", weekStart.toString());
        body.put("finalize", finalize);
        body.put("classId", classId);
        return readData(postJson("/api/v1/internal/weekly-summaries/run", token, body.toString()));
    }

    private JsonNode readSummaryDetail(String token, long summaryId) throws Exception {
        return readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId, token));
    }

    private JsonNode rowOf(JsonNode detail, long memberId) {
        for (JsonNode row : detail.path("rows")) {
            if (row.path("memberId").asLong() == memberId) {
                return row;
            }
        }
        throw new IllegalStateException("周汇总中未找到成员：" + memberId);
    }

    private long createClass(String token, String name) throws Exception {
        return readData(postJson("/api/v1/teacher/classes", token,
                objectMapper.createObjectNode().put("name", name).toString())).path("id").asLong();
    }

    private long addStudent(String token, long classId, String phone, String displayName) throws Exception {
        ObjectNode body = objectMapper.createObjectNode().put("phone", phone).put("displayName", displayName);
        return readData(postJson("/api/v1/teacher/classes/" + classId + "/members/by-phone", token,
                body.toString())).path("member").path("id").asLong();
    }

    private JsonNode publish(long classId, String token) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.putArray("classIds").add(classId);
        ArrayNode sections = body.putArray("sections");
        sections.addObject().put("lessonId", LESSON_ID).put("pageId", PAGE_FOUR_ID)
                .put("sectionId", SECTION_A).put("read", true).put("recite", false);
        sections.addObject().put("lessonId", LESSON_ID).put("pageId", PAGE_FOUR_ID)
                .put("sectionId", SECTION_B).put("read", false).put("recite", true);
        body.put("readScoreLine", 80);
        body.put("readValidCount", 1);
        body.put("reciteScoreLine", 80);
        body.putArray("otherTags");
        body.put("otherDescription", "");
        body.put("dueAt", LocalDateTime.now(SUMMARY_ZONE).plusDays(3).toString());
        return readData(postJson("/api/v1/teacher/homeworks", token, body.toString()));
    }

    private JsonNode submitRecording(String token, long assignmentId, long sectionId, int mode, int score)
            throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("mode", mode);
        ObjectNode result = body.putObject("result");
        result.put("SuggestedScore", score);
        result.put("PronAccuracy", 0.85);
        result.put("PronFluency", 0.9);
        result.put("PronCompletion", 0.95);
        ObjectNode word = result.putArray("Words").addObject();
        word.put("Word", "Hello");
        word.put("ReferenceWord", "Hello_1");
        word.put("PronAccuracy", 0.9);
        word.put("MatchTag", 0);
        return readData(postJson("/api/v1/homeworks/" + assignmentId + "/sections/" + sectionId
                + "/recordings", token, body.toString()));
    }

    private long snapshotSectionId(JsonNode assignment, long sourceSectionId) {
        for (JsonNode section : assignment.path("sections")) {
            if (section.path("sourceSectionId").asLong() == sourceSectionId) {
                return section.path("id").asLong();
            }
        }
        throw new IllegalStateException("未找到来源板块：" + sourceSectionId);
    }

    private ResultActions postJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(post(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions getWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(AUTH, bearer(token)));
    }

    private JsonNode readPage(String path, String token) throws Exception {
        String json = mockMvc.perform(get(path).header(AUTH, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json);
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
