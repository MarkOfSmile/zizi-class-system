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
import org.springframework.mock.web.MockMultipartFile;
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
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 班级朗读作业应用级测试：建班/加入/发作业/听读背写/周汇总全链路与权限、错误码。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClassHomeworkApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13900000001";

    private static final String STUDENT_PHONE = "13900000002";

    private static final String LATE_STUDENT_PHONE = "13900000003";

    private static final String ADMIN_ONLY_PHONE = "13900000004";

    private static final String OTHER_TEACHER_PHONE = "13900000005";

    private static final String TEXTBOOK_UNIT = "Unit 1";

    private static final int SAMPLE_RATE = 16000;

    private static final double TONE_AMPLITUDE = 12000.0;

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /** 每个测试内课本年级递减，避免同一册课本重复创建。 */
    private int nextGrade = 6;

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
        jdbcTemplate.update("DELETE FROM cs_class");
        jdbcTemplate.update("DELETE FROM cs_reading_record");
        jdbcTemplate.update("DELETE FROM cs_lesson_sentence");
        jdbcTemplate.update("DELETE FROM cs_lesson");
        jdbcTemplate.update("DELETE FROM cs_textbook");
        jdbcTemplate.update("DELETE FROM cs_note");
        jdbcTemplate.update("DELETE FROM cs_user");
    }

    @Test
    void shouldPublishHomeworkAndCompleteStudentFlow() throws Exception {
        Login admin = login(TEACHER_PHONE);
        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1, is_teacher = 1 WHERE id = ?", admin.userId());
        Login student = login(STUDENT_PHONE);
        Login lateStudent = login(LATE_STUDENT_PHONE);

        long audioLessonId = createLesson(admin.token, "Hello", List.of("I like apples.", "You are great."),
                true);
        long plainLessonId = createLesson(admin.token, "Morning", List.of("Good morning."), false);

        long classId = createClass(admin.token, "周日下午班");
        JsonNode joinPreview = readData(getWithToken("/api/v1/classes/join/preview?inviteCode="
                + inviteCodeOf(admin.token, classId), admin.token));
        assertEquals(0, joinPreview.path("placeholders").size());

        JsonNode placeholder = readData(postJson("/api/v1/teacher/classes/" + classId + "/members", admin.token,
                objectMapper.createObjectNode().put("displayName", "小明")));
        long placeholderId = placeholder.path("id").asLong();

        ObjectNode joinBody = objectMapper.createObjectNode();
        joinBody.put("inviteCode", inviteCodeOf(admin.token, classId));
        joinBody.put("displayName", "小明");
        joinBody.put("claimedMemberId", placeholderId);
        JsonNode joined = readData(postJson("/api/v1/classes/join", student.token, joinBody));
        assertTrue(joined.path("member").path("joined").asBoolean());

        expectCode(postJson("/api/v1/classes/join", student.token, joinBody), "14007");

        // 未加入占位学生
        JsonNode unjoinedPlaceholder = readData(postJson("/api/v1/teacher/classes/" + classId + "/members",
                admin.token, objectMapper.createObjectNode().put("displayName", "小刚")));

        ObjectNode publishBody = objectMapper.createObjectNode();
        publishBody.putArray("classIds").add(classId);
        ArrayNode lessons = publishBody.putArray("lessons");
        lessons.addObject().put("lessonId", audioLessonId);
        lessons.addObject().put("lessonId", plainLessonId);
        publishBody.put("writingRequirement", "用四线三格抄写单词，每词两遍。");
        publishBody.put("dueAt", LocalDateTime.now().plusDays(5).withNano(0).toString());
        JsonNode homework = readData(postJson("/api/v1/teacher/homeworks", admin.token, publishBody));
        long homeworkId = homework.path("id").asLong();
        assertEquals(2, homework.path("lessons").size());
        assertTrue(homework.path("lessons").get(0).path("audioReady").asBoolean());
        assertTrue(homework.path("title").asText().contains("作业"));

        JsonNode classes = readData(getWithToken("/api/v1/classes", student.token));
        assertEquals(1, classes.size());
        assertEquals(1, classes.get(0).path("pendingHomeworkCount").asInt());

        JsonNode page = readPage(student.token, classId, 1, 20);
        assertEquals(1, page.path("pageParam").path("total").asInt());
        JsonNode summary = page.path("data").get(0);
        assertEquals(homeworkId, summary.path("id").asLong());
        assertTrue(summary.path("hasListen").asBoolean());
        assertEquals(3, summary.path("readTotal").asInt());

        JsonNode detail = readData(getWithToken("/api/v1/homeworks/" + homeworkId, student.token));
        assertEquals(2, detail.path("lessons").size());
        long audioSnapshotId = detail.path("lessons").get(0).path("id").asLong();
        long plainSnapshotId = detail.path("lessons").get(1).path("id").asLong();
        assertEquals(1, detail.path("listen").path("lessons").size());
        assertEquals(0, detail.path("writing").path("status").asInt());

        // 晚加入学生看不到发布前的作业
        ObjectNode lateJoin = objectMapper.createObjectNode();
        lateJoin.put("inviteCode", inviteCodeOf(admin.token, classId));
        lateJoin.put("displayName", "小晚");
        readData(postJson("/api/v1/classes/join", lateStudent.token, lateJoin));
        assertEquals(0, readPage(lateStudent.token, classId, 1, 20).path("data").size());

        // 听力：播放到距结尾 1 秒内完成
        ObjectNode listenBody = objectMapper.createObjectNode();
        listenBody.put("lessonSnapshotId", audioSnapshotId);
        listenBody.put("positionMs", 2000);
        JsonNode listen = readData(postJson("/api/v1/homeworks/" + homeworkId + "/listen-progress", student.token,
                listenBody));
        assertTrue(listen.path("lesson").path("completed").asBoolean());
        assertEquals(2, listen.path("task").path("status").asInt());

        // 读：先长录音产生错词，再短录音全对，取最好一次
        JsonNode firstRead = evaluate(student.token, homeworkId, 2, audioSnapshotId, 1, wav(3000));
        assertTrue(firstRead.path("sentence").path("attempts").asInt() >= 1);
        assertEquals(1, firstRead.path("sentence").path("bestProblemCount").asInt());
        JsonNode improved = evaluate(student.token, homeworkId, 2, audioSnapshotId, 1, wav(1000));
        assertEquals(0, improved.path("sentence").path("bestProblemCount").asInt());
        assertEquals(2, improved.path("sentence").path("attempts").asInt());
        evaluate(student.token, homeworkId, 2, audioSnapshotId, 2, wav(1000));
        evaluate(student.token, homeworkId, 2, plainSnapshotId, 1, wav(1000));

        JsonNode readResults = readData(getWithToken(
                "/api/v1/homeworks/" + homeworkId + "/tasks/2/results", student.token));
        assertEquals(1, readResults.path("task").path("status").asInt());
        assertEquals(3, readResults.path("task").path("attemptedSentences").asInt());
        JsonNode submitted = readData(postJson("/api/v1/homeworks/" + homeworkId + "/tasks/2/submit",
                student.token, null));
        assertEquals(2, submitted.path("task").path("status").asInt());

        // 背
        evaluate(student.token, homeworkId, 3, audioSnapshotId, 1, wav(1000));
        evaluate(student.token, homeworkId, 3, audioSnapshotId, 2, wav(1000));
        evaluate(student.token, homeworkId, 3, plainSnapshotId, 1, wav(1000));
        readData(postJson("/api/v1/homeworks/" + homeworkId + "/tasks/3/submit", student.token, null));

        // 写
        JsonNode writing = uploadPhoto(student.token, homeworkId, "writing.png", png());
        assertEquals(1, writing.path("photos").size());
        JsonNode submittedWriting = readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/submit",
                student.token, null));
        assertEquals(1, submittedWriting.path("status").asInt());
        expectCode(postJson("/api/v1/homeworks/" + homeworkId + "/tasks/2/submit", admin.token, null), "16001");

        // 周汇总：把作业挪到上一自然周，学生1在发布前加入
        LocalDate weekStart = LocalDate.now(ZONE)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        jdbcTemplate.update("UPDATE cs_homework SET published_at = ? WHERE id = ?",
                weekStart.plusDays(2).atTime(10, 0), homeworkId);
        jdbcTemplate.update("UPDATE cs_class_member SET joined_at = ? WHERE id = ?",
                weekStart.plusDays(1).atTime(9, 0), joined.path("member").path("id").asLong());
        jdbcTemplate.update("UPDATE cs_class_member SET joined_at = ? WHERE class_id = ? AND display_name = ?",
                weekStart.plusDays(5).atTime(9, 0), classId, "小晚");

        ObjectNode runBody = objectMapper.createObjectNode();
        runBody.put("weekStart", weekStart.toString());
        readData(postJson("/api/v1/internal/weekly-summaries/run", admin.token, runBody));

        JsonNode summaryPage = readPageWithToken("/api/v1/teacher/classes/" + classId
                + "/weekly-summaries", admin.token, 1, 20);
        assertEquals(1, summaryPage.path("pageParam").path("total").asInt());
        long summaryId = summaryPage.path("data").get(0).path("id").asLong();
        JsonNode summaryDetail = readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId,
                admin.token));
        assertEquals(3, summaryDetail.path("rows").size());
        JsonNode studentRow = findRow(summaryDetail, "小明");
        assertEquals(1, studentRow.path("listenStatus").asInt());
        assertEquals(1, studentRow.path("readStatus").asInt());
        assertEquals(1, studentRow.path("reciteStatus").asInt());
        assertEquals(0, studentRow.path("corrections").size());
        JsonNode lateRow = findRow(summaryDetail, "小晚");
        assertEquals(2, lateRow.path("listenStatus").asInt());
        assertEquals(2, lateRow.path("readStatus").asInt());
        assertEquals(2, lateRow.path("reciteStatus").asInt());
        JsonNode placeholderRow = findRow(summaryDetail, unjoinedPlaceholder.path("displayName").asText());
        assertEquals(0, placeholderRow.path("listenStatus").asInt());
        assertEquals(0, placeholderRow.path("readStatus").asInt());
        assertTrue(hasFlag(placeholderRow.path("corrections"), "NOT_JOINED"));

        JsonNode studentDetail = readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId
                + "/members/" + joined.path("member").path("id").asText(), admin.token));
        assertEquals(1, studentDetail.path("homeworks").size());
        assertEquals(1, studentDetail.path("homeworks").get(0).path("writing").path("status").asInt());

        // 批改书写
        JsonNode graded = readData(putJson("/api/v1/teacher/homeworks/" + homeworkId + "/members/"
                + joined.path("member").path("id").asText() + "/writing/grade", admin.token,
                objectMapper.createObjectNode().put("passed", true)));
        assertEquals(2, graded.path("status").asInt());
        assertEquals(2, readData(getWithToken("/api/v1/homeworks/" + homeworkId + "/writing", student.token))
                .path("status").asInt());

        // 定稿后不再更新
        runBody.put("finalize", true);
        readData(postJson("/api/v1/internal/weekly-summaries/run", admin.token, runBody));
        JsonNode finalized = readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId, admin.token));
        assertEquals(1, finalized.path("status").asInt());
        evaluate(student.token, homeworkId, 2, audioSnapshotId, 1, wav(3000));
        readData(postJson("/api/v1/internal/weekly-summaries/run", admin.token, runBody));
        JsonNode unchanged = readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId, admin.token));
        assertEquals(1, findRow(unchanged, "小明").path("readStatus").asInt());

        // 移出晚加入学生后汇总行消失
        readData(deleteWithToken("/api/v1/teacher/classes/" + classId + "/members/"
                + lateRow.path("memberId").asText(), admin.token));
        JsonNode afterRemove = readData(getWithToken("/api/v1/teacher/weekly-summaries/" + summaryId, admin.token));
        assertEquals(2, afterRemove.path("rows").size());
    }

    @Test
    void shouldEnforceClassAndHomeworkRules() throws Exception {
        Login admin = login(TEACHER_PHONE);
        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1, is_teacher = 1 WHERE id = ?", admin.userId());
        Login adminOnly = login(ADMIN_ONLY_PHONE);
        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1 WHERE id = ?", adminOnly.userId());
        Login student = login(STUDENT_PHONE);
        Login otherTeacher = login(OTHER_TEACHER_PHONE);
        jdbcTemplate.update("UPDATE cs_user SET is_teacher = 1 WHERE id = ?", otherTeacher.userId());

        expectCode(getWithToken("/api/v1/teacher/classes", adminOnly.token), "11004");
        expectCode(postJson("/api/v1/teacher/classes", adminOnly.token,
                objectMapper.createObjectNode().put("name", "无权限班")), "11004");

        long classId = createClass(admin.token, "周三晚班");
        expectCode(postJson("/api/v1/teacher/classes", admin.token,
                objectMapper.createObjectNode().put("name", "周三晚班")), "14003");
        expectCode(postJson("/api/v1/teacher/classes", admin.token,
                objectMapper.createObjectNode().put("name", " ")), "14002");
        expectCode(getWithToken("/api/v1/teacher/classes/" + classId, otherTeacher.token), "14001");
        expectCode(postJson("/api/v1/classes/join", student.token,
                objectMapper.createObjectNode().put("inviteCode", "BADCODE1").put("displayName", "小明")), "14006");

        long lessonId = createLesson(admin.token, "Hello", List.of("I like apples."), false);
        ObjectNode publish = objectMapper.createObjectNode();
        publish.putArray("classIds").add(classId);
        publish.putArray("lessons");
        publish.put("writingRequirement", "抄写单词");
        publish.put("dueAt", LocalDateTime.now().plusDays(1).withNano(0).toString());
        expectCode(postJson("/api/v1/teacher/homeworks", admin.token, publish), "16003");

        publish.withArray("lessons").addObject().put("lessonId", lessonId);
        publish.withArray("lessons").addObject().put("lessonId", lessonId);
        expectCode(postJson("/api/v1/teacher/homeworks", admin.token, publish), "16004");

        publish.withArray("lessons").removeAll();
        publish.withArray("lessons").addObject().put("lessonId", lessonId);
        publish.put("dueAt", LocalDateTime.now().minusDays(1).withNano(0).toString());
        expectCode(postJson("/api/v1/teacher/homeworks", admin.token, publish), "16002");

        publish.put("dueAt", LocalDateTime.now().plusDays(1).withNano(0).toString());
        JsonNode homework = readData(postJson("/api/v1/teacher/homeworks", admin.token, publish));
        long homeworkId = homework.path("id").asLong();
        expectCode(getWithToken("/api/v1/homeworks/" + homeworkId, student.token), "16001");
        expectCode(getWithToken("/api/v1/homeworks/" + homeworkId, otherTeacher.token), "16001");
        expectCode(getWithToken("/api/v1/teacher/homeworks/" + homeworkId, otherTeacher.token), "16001");

        ObjectNode update = objectMapper.createObjectNode();
        update.putArray("lessons").addObject().put("lessonId", lessonId);
        update.put("writingRequirement", "抄写两遍");
        update.put("dueAt", LocalDateTime.now().plusDays(2).withNano(0).toString());
        expectCode(putJson("/api/v1/teacher/homeworks/" + homeworkId, otherTeacher.token, update), "16001");

        // 班级人数上限
        for (int i = 0; i < 100; i++) {
            jdbcTemplate.update("INSERT INTO cs_class_member (id, class_id, display_name, name_sort, joined, "
                            + "deleted) VALUES (?, ?, ?, ?, 0, 0)",
                    System.nanoTime() + i, classId, "占位" + i, "zhanwei" + i);
        }
        expectCode(postJson("/api/v1/teacher/classes/" + classId + "/members", admin.token,
                objectMapper.createObjectNode().put("displayName", "超员")), "14005");

        // 删除班级后老师与学生都看不到
        readData(deleteWithToken("/api/v1/teacher/classes/" + classId, admin.token));
        assertEquals(0, readData(getWithToken("/api/v1/teacher/classes", admin.token)).size());
    }

    private JsonNode evaluate(String token, long homeworkId, int taskType, long snapshotId, int seq, byte[] audio)
            throws Exception {
        MockMultipartFile file = new MockMultipartFile("audio", "answer.wav", "audio/wav", audio);
        return readData(mockMvc.perform(multipart("/api/v1/homeworks/" + homeworkId + "/speech-evaluations")
                .file(file)
                .param("taskType", String.valueOf(taskType))
                .param("lessonSnapshotId", String.valueOf(snapshotId))
                .param("seq", String.valueOf(seq))
                .header(AUTH, bearer(token))));
    }

    private JsonNode uploadPhoto(String token, long homeworkId, String fileName, byte[] bytes) throws Exception {
        MockMultipartFile file = new MockMultipartFile("photo", fileName, "image/png", bytes);
        return readData(mockMvc.perform(multipart("/api/v1/homeworks/" + homeworkId + "/writing/photos")
                .file(file)
                .header(AUTH, bearer(token))));
    }

    private long createClass(String token, String name) throws Exception {
        return readData(postJson("/api/v1/teacher/classes", token,
                objectMapper.createObjectNode().put("name", name))).path("id").asLong();
    }

    private String inviteCodeOf(String token, long classId) throws Exception {
        return readData(getWithToken("/api/v1/teacher/classes/" + classId, token))
                .path("inviteCode").asText();
    }

    private long createLesson(String token, String title, List<String> sentences, boolean withAudio)
            throws Exception {
        long textbookId = readData(postJson("/api/v1/admin/textbooks", token,
                objectMapper.createObjectNode().put("grade", nextGrade--).put("semester", 1))).path("id").asLong();
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", TEXTBOOK_UNIT);
        body.put("title", title);
        body.put("content", String.join(" ", sentences));
        ArrayNode array = body.putArray("sentences");
        sentences.forEach(text -> array.addObject().put("text", text));
        long lessonId = readData(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token, body))
                .path("id").asLong();
        if (withAudio) {
            byte[] wav = wav(3000);
            MockMultipartFile file = new MockMultipartFile("file", "demo.wav", "audio/wav", wav);
            long audioSize = wav.length;
            String fileId = readData(mockMvc.perform(multipart("/api/v1/files").file(file)
                    .header(AUTH, bearer(token)))).path("fileId").asText();
            jdbcTemplate.update("UPDATE cs_lesson SET audio_file_id = ?, audio_file_name = 'demo.wav', "
                            + "audio_content_type = 'audio/wav', audio_size = ?, audio_duration_ms = 3000, "
                            + "audio_ready = 1 WHERE id = ?",
                    fileId, audioSize, lessonId);
        }
        return lessonId;
    }

    private JsonNode findRow(JsonNode node, String displayName) {
        for (JsonNode row : node.path("rows")) {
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

    private ResultActions postJson(String path, String token, ObjectNode body) throws Exception {
        var request = post(path).header(AUTH, bearer(token));
        return mockMvc.perform(body == null ? request
                : request.contentType(MediaType.APPLICATION_JSON).content(body.toString()));
    }

    private ResultActions putJson(String path, String token, ObjectNode body) throws Exception {
        return mockMvc.perform(put(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body.toString()));
    }

    private ResultActions deleteWithToken(String path, String token) throws Exception {
        return mockMvc.perform(delete(path).header(AUTH, bearer(token)));
    }

    private ResultActions getWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(AUTH, bearer(token)));
    }

    private JsonNode readPage(String token, long classId, long pageNum, long pageSize) throws Exception {
        return readPageWithToken("/api/v1/classes/" + classId + "/homeworks", token, pageNum, pageSize);
    }

    private JsonNode readPageWithToken(String path, String token, long pageNum, long pageSize) throws Exception {
        String json = mockMvc.perform(get(path).header(AUTH, bearer(token))
                        .param("pageNum", String.valueOf(pageNum))
                        .param("pageSize", String.valueOf(pageSize)))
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

    private void expectCode(ResultActions actions, String code) throws Exception {
        String json = actions.andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(code, objectMapper.readTree(json).path("code").asText());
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

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static byte[] png() {
        return new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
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
