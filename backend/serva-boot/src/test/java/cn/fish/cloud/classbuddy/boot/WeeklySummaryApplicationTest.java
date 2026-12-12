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

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 周汇总回归：听未完成、读完成、背未完成的学生行与纠正项。
 *
 * <p>把作业发布时间与学生加入时间改到上一自然周后触发汇总，避免依赖真实时钟跨周。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WeeklySummaryApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13900000021";

    private static final String STUDENT_PHONE = "13900000022";

    private static final String FIRST_TEXT = "I like apples.";

    private static final String SECOND_TEXT = "You are great.";

    private static final int SAMPLE_RATE = 16000;

    private static final double TONE_AMPLITUDE = 12000.0;

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM cs_weekly_summary_row");
        jdbcTemplate.update("DELETE FROM cs_weekly_summary");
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
    void shouldShowListenAndReciteUnfinishedWithCorrections() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(STUDENT_PHONE);
        long lessonId = createAudioLesson(teacher.token);
        long classId = createClass(teacher.token, "周汇总班");
        long memberId = joinClass(teacher.token, student.token, classId);
        long homeworkId = publish(teacher.token, classId, lessonId);
        long audioSnapshotId = lessonSnapshotId(student.token, homeworkId);

        // 读：两句全对并提交；背：只评一句且读错，不提交；听：不上报进度
        evaluate(student.token, homeworkId, 2, audioSnapshotId, 1, FIRST_TEXT, 95, null);
        evaluate(student.token, homeworkId, 2, audioSnapshotId, 2, SECOND_TEXT, 95, null);
        postJson("/api/v1/homeworks/" + homeworkId + "/tasks/2/submit", student.token, null);
        evaluate(student.token, homeworkId, 3, audioSnapshotId, 1, FIRST_TEXT, 70, "apples.");

        LocalDate weekStart = LocalDate.now(ZONE)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        jdbcTemplate.update("UPDATE cs_homework SET published_at = ? WHERE id = ?",
                weekStart.plusDays(2).atTime(10, 0), homeworkId);
        jdbcTemplate.update("UPDATE cs_class_member SET joined_at = ? WHERE id = ?",
                weekStart.plusDays(1).atTime(9, 0), memberId);

        ObjectNode runBody = objectMapper.createObjectNode();
        runBody.put("weekStart", weekStart.toString());
        readData(postJson("/api/v1/internal/weekly-summaries/run", teacher.token, runBody));

        JsonNode page = readPage("/api/v1/teacher/classes/" + classId + "/weekly-summaries",
                teacher.token, 1, 20);
        assertEquals(1, page.path("pageParam").path("total").asInt());
        long summaryId = page.path("data").get(0).path("id").asLong();
        JsonNode detail = readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId,
                teacher.token));
        JsonNode row = findRow(detail, "小明");

        assertEquals(0, row.path("listenStatus").asInt());
        assertEquals(1, row.path("readStatus").asInt());
        assertEquals(0, row.path("reciteStatus").asInt());
        assertTrue(hasFlag(row.path("corrections"), "LISTEN_UNFINISHED"));
        assertTrue(hasFlag(row.path("corrections"), "UNFINISHED"));
        assertTrue(hasWord(row.path("corrections"), "apples.", "MISREAD"));
    }

    private JsonNode lessonSnapshotIdOf(String token, long homeworkId) throws Exception {
        return readData(getWithToken("/api/v1/homeworks/" + homeworkId, token));
    }

    private long lessonSnapshotId(String token, long homeworkId) throws Exception {
        return lessonSnapshotIdOf(token, homeworkId).path("lessons").get(0).path("id").asLong();
    }

    private long createAudioLesson(String token) throws Exception {
        long textbookId = readData(postJson("/api/v1/admin/textbooks", token,
                objectMapper.createObjectNode().put("grade", 6).put("semester", 1))).path("id").asLong();
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", "Unit 1");
        body.put("title", "Summary");
        body.put("content", FIRST_TEXT + " " + SECOND_TEXT);
        ArrayNode sentences = body.putArray("sentences");
        sentences.addObject().put("text", FIRST_TEXT);
        sentences.addObject().put("text", SECOND_TEXT);
        long lessonId = readData(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token, body))
                .path("id").asLong();

        byte[] wav = wav(3000);
        JsonNode grant = readData(postJson("/api/v1/admin/lessons/" + lessonId + "/audio/uploads", token,
                objectMapper.createObjectNode()
                        .put("fileName", "demo.wav")
                        .put("contentType", "audio/wav")
                        .put("size", wav.length)));
        mockMvc.perform(put(grant.path("url").asText())
                        .contentType(MediaType.parseMediaType("audio/wav")).content(wav))
                .andExpect(status().isOk());
        JsonNode completed = readData(postJson("/api/v1/admin/lessons/" + lessonId + "/audio/complete", token,
                objectMapper.createObjectNode().put("uploadToken", grant.path("uploadToken").asText())));
        assertTrue(completed.path("audioReady").asBoolean());
        return lessonId;
    }

    private long createClass(String token, String name) throws Exception {
        return readData(postJson("/api/v1/teacher/classes", token,
                objectMapper.createObjectNode().put("name", name))).path("id").asLong();
    }

    private long joinClass(String teacherToken, String studentToken, long classId) throws Exception {
        String inviteCode = readData(getWithToken("/api/v1/teacher/classes/" + classId, teacherToken))
                .path("inviteCode").asText();
        return readData(postJson("/api/v1/classes/join", studentToken,
                objectMapper.createObjectNode().put("inviteCode", inviteCode).put("displayName", "小明")))
                .path("member").path("id").asLong();
    }

    private long publish(String token, long classId, long lessonId) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.putArray("classIds").add(classId);
        body.putArray("lessons").addObject().put("lessonId", lessonId);
        body.put("writingRequirement", "抄写单词");
        body.put("dueAt", LocalDateTime.now().plusDays(3).withNano(0).toString());
        return readData(postJson("/api/v1/teacher/homeworks", token, body)).path("id").asLong();
    }

    private void evaluate(String token, long homeworkId, int taskType, long snapshotId, int seq,
                          String referenceText, int score, String misreadWord) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("taskType", taskType);
        body.put("lessonSnapshotId", snapshotId);
        body.put("seq", seq);
        body.set("result", resultJson(referenceText, score, misreadWord));
        readData(postJson("/api/v1/homeworks/" + homeworkId + "/speech-results", token, body));
    }

    private ObjectNode resultJson(String referenceText, int score, String misreadWord) {
        ObjectNode result = objectMapper.createObjectNode();
        result.put("SuggestedScore", score);
        result.put("PronAccuracy", score);
        result.put("PronFluency", 80);
        result.put("PronCompletion", 90);
        ArrayNode words = result.putArray("Words");
        String[] tokens = referenceText.split("\\s+");
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            boolean misread = misreadWord != null && normalize(token).equals(normalize(misreadWord));
            words.addObject()
                    .put("Word", token)
                    .put("ReferenceWord", token + "_" + (i + 1))
                    .put("PronAccuracy", misread ? 30 : 90)
                    .put("PronFluency", 80)
                    .put("MatchTag", 0);
        }
        return result;
    }

    private JsonNode findRow(JsonNode detail, String displayName) {
        for (JsonNode row : detail.path("rows")) {
            if (displayName.equals(row.path("displayName").asText())) {
                return row;
            }
        }
        throw new AssertionError("row not found: " + displayName);
    }

    private boolean hasFlag(JsonNode corrections, String flag) {
        for (JsonNode correction : corrections) {
            if (flag.equals(correction.path("flag").asText())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasWord(JsonNode corrections, String word, String type) {
        for (JsonNode correction : corrections) {
            if (word.equals(correction.path("word").asText())
                    && type.equals(correction.path("type").asText())) {
                return true;
            }
        }
        return false;
    }

    private JsonNode readPage(String path, String token, long pageNum, long pageSize) throws Exception {
        String json = mockMvc.perform(get(path).header(AUTH, bearer(token))
                        .param("pageNum", String.valueOf(pageNum))
                        .param("pageSize", String.valueOf(pageSize)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json);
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

    private static String normalize(String word) {
        return word == null ? "" : word.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9']", "");
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static byte[] wav(int durationMs) throws Exception {
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        int samples = durationMs * SAMPLE_RATE / 1000;
        for (int i = 0; i < samples; i++) {
            int sample = (int) Math.round(Math.sin(2 * Math.PI * 440 * i / SAMPLE_RATE) * TONE_AMPLITUDE);
            pcm.write(sample & 0xFF);
            pcm.write((sample >> 8) & 0xFF);
        }
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        ByteArrayOutputStream wav = new ByteArrayOutputStream();
        try (AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(pcm.toByteArray()), format, pcm.size() / 2)) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, wav);
        }
        return wav.toByteArray();
    }

    private record Login(long userId, String token) {
    }
}
