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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 班级朗读作业应用级测试：发布、听力、读/背结果上报、书写照片直传与权限、错误码。
 *
 * <p>示范音频与书写照片经本地存储签名端点直传；评测结果由测试构造腾讯云新版结构 JSON 上报，
 * 不依赖外部对象存储、录音上传与真实评测厂商。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClassHomeworkApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String STORAGE_PREFIX = "/api/v1/storage/";

    private static final String TEACHER_PHONE = "13900000001";

    private static final String STUDENT_PHONE = "13900000002";

    private static final String LATE_STUDENT_PHONE = "13900000003";

    private static final String OUTSIDER_PHONE = "13900000005";

    private static final String CO_TEACHER_PHONE = "13900000007";

    private static final String UNIT = "Unit 1";

    private static final int SAMPLE_RATE = 16000;

    private static final double TONE_AMPLITUDE = 12000.0;

    private static final long PHOTO_MAX_SIZE = 20L * 1024 * 1024;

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
        jdbcTemplate.update("DELETE FROM cs_class_teacher");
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
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(STUDENT_PHONE);
        Login lateStudent = login(LATE_STUDENT_PHONE);
        Login outsider = login(OUTSIDER_PHONE);

        AudioLesson audioLesson = createAudioLesson(teacher.token, "Hello",
                List.of("I like apples.", "You are great."));
        long plainLessonId = createPlainLesson(teacher.token, "Morning", List.of("Good morning."));

        long classId = createClass(teacher.token, "周日下午班");
        JsonNode placeholder = readData(postJson("/api/v1/teacher/classes/" + classId + "/members",
                teacher.token, objectMapper.createObjectNode().put("displayName", "小明")));
        ObjectNode joinBody = objectMapper.createObjectNode();
        joinBody.put("inviteCode", inviteCodeOf(teacher.token, classId));
        joinBody.put("displayName", "小明");
        joinBody.put("claimedMemberId", placeholder.path("id").asLong());
        JsonNode joined = readData(postJson("/api/v1/classes/join", student.token, joinBody));

        JsonNode homework = publish(teacher.token, classId, audioLesson.id(), plainLessonId);
        long homeworkId = homework.path("id").asLong();
        assertEquals(2, homework.path("lessons").size());
        assertEquals(audioLesson.audioVersion(), homework.path("lessons").get(0).path("audioVersion").asText());
        assertTrue(homework.path("lessons").get(0).path("audioReady").asBoolean());
        JsonNode classBeforeSubmit = readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token));
        assertTrue(classBeforeSubmit.path("members").get(0).path("pendingHomework").asBoolean());

        JsonNode classes = readData(getWithToken("/api/v1/classes", student.token));
        assertEquals(1, classes.get(0).path("pendingHomeworkCount").asInt());
        JsonNode page = readPage(student.token, classId, 1, 20);
        assertEquals(1, page.path("pageParam").path("total").asInt());
        assertEquals(3, page.path("data").get(0).path("readTotal").asInt());

        JsonNode detail = readData(getWithToken("/api/v1/homeworks/" + homeworkId, student.token));
        long audioSnapshotId = detail.path("lessons").get(0).path("id").asLong();
        long plainSnapshotId = detail.path("lessons").get(1).path("id").asLong();
        assertEquals(audioLesson.audioVersion(), detail.path("lessons").get(0).path("audioVersion").asText());
        assertEquals(1, detail.path("listen").path("lessons").size());
        assertEquals(0, detail.path("writing").path("status").asInt());

        ObjectNode lateJoin = objectMapper.createObjectNode();
        lateJoin.put("inviteCode", inviteCodeOf(teacher.token, classId));
        lateJoin.put("displayName", "小晚");
        readData(postJson("/api/v1/classes/join", lateStudent.token, lateJoin));
        assertEquals(0, readPage(lateStudent.token, classId, 1, 20).path("data").size());

        assertSnapshotAudioLink(student.token, homeworkId, audioSnapshotId, audioLesson);
        assertListenCompleted(student.token, homeworkId, audioSnapshotId);
        assertReadFlow(student.token, homeworkId, audioSnapshotId, plainSnapshotId);
        assertReciteFlow(student.token, homeworkId, audioSnapshotId, plainSnapshotId);
        assertWritingFlow(student.token, homeworkId, joined.path("member").path("id").asLong(),
                teacher.token);
        JsonNode classAfterSubmit = readData(getWithToken("/api/v1/teacher/classes/" + classId, teacher.token));
        assertFalse(classAfterSubmit.path("members").get(0).path("pendingHomework").asBoolean());

        JsonNode studentSubmission = readData(getWithToken("/api/v1/teacher/classes/" + classId
                + "/members/" + joined.path("member").path("id").asLong() + "/submissions", teacher.token));
        assertEquals("小明", studentSubmission.path("displayName").asText());
        assertTrue(studentSubmission.path("joined").asBoolean());
        assertEquals(1, studentSubmission.path("homeworks").size());
        JsonNode submission = studentSubmission.path("homeworks").get(0);
        assertEquals(homeworkId, submission.path("homeworkId").asLong());
        assertEquals(2, submission.path("listen").path("status").asInt());
        assertEquals(2, submission.path("read").path("task").path("status").asInt());
        assertEquals(2, submission.path("read").path("lessons").get(0).path("sentences").size());
        assertEquals(2, submission.path("recite").path("task").path("status").asInt());
        assertEquals(2, submission.path("writing").path("status").asInt());
        assertEquals(6, submission.path("writing").path("photos").size());

        expectCode(getWithToken("/api/v1/homeworks/" + homeworkId, outsider.token), "16001");
        expectCode(postJson("/api/v1/homeworks/" + homeworkId + "/speech-results", outsider.token,
                speechBody(2, audioSnapshotId, 1, "I like apples.", 88, null)), "16001");
        expectCode(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photo-uploads", outsider.token,
                photoUploadBody("x.png", "image/png", 12)), "16001");
    }

    @Test
    void shouldAllowPartialReadSubmission() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login student = login(STUDENT_PHONE);
        long firstLessonId = createPlainLesson(teacher.token, "Partial One",
                List.of("I can read this.", "This is second."));
        long secondLessonId = createPlainLesson(teacher.token, "Partial Two", List.of("Another sentence."));
        long classId = createClass(teacher.token, "部分提交班");
        ObjectNode addStudent = objectMapper.createObjectNode();
        addStudent.put("phone", STUDENT_PHONE);
        addStudent.put("displayName", "小明");
        readData(postJson("/api/v1/teacher/classes/" + classId + "/members/by-phone",
                teacher.token, addStudent));

        JsonNode homework = publish(teacher.token, classId, firstLessonId, secondLessonId);
        long homeworkId = homework.path("id").asLong();
        JsonNode detail = readData(getWithToken("/api/v1/homeworks/" + homeworkId, student.token));
        long snapshotId = detail.path("lessons").get(0).path("id").asLong();
        evaluate(student.token, homeworkId, 2, snapshotId, 1, "I can read this.");

        JsonNode submitted = readData(postJson("/api/v1/homeworks/" + homeworkId + "/tasks/2/submit",
                student.token, null));
        assertEquals(2, submitted.path("task").path("status").asInt());
        assertEquals(1, submitted.path("task").path("attemptedSentences").asInt());
        assertEquals(3, submitted.path("task").path("totalSentences").asInt());
    }

    @Test
    void shouldAllowCoTeacherToViewClassAndGradeHomework() throws Exception {
        Login owner = teacherLogin("13900000011");
        Login coTeacher = teacherLogin(CO_TEACHER_PHONE);
        Login outsider = teacherLogin("13900000012");
        Login student = login(STUDENT_PHONE);
        long firstLessonId = createPlainLesson(owner.token, "Together", List.of("We read together."));
        long secondLessonId = createPlainLesson(owner.token, "Again", List.of("Read it again."));
        long classId = createClass(owner.token, "协作班");

        ObjectNode addStudent = objectMapper.createObjectNode();
        addStudent.put("phone", STUDENT_PHONE);
        addStudent.put("displayName", "小明");
        JsonNode studentAdded = readData(postJson("/api/v1/teacher/classes/" + classId
                + "/members/by-phone", owner.token, addStudent));
        assertEquals("student", studentAdded.path("type").asText());
        long memberId = studentAdded.path("member").path("id").asLong();

        ObjectNode addTeacher = objectMapper.createObjectNode();
        addTeacher.put("phone", CO_TEACHER_PHONE);
        JsonNode teacherAdded = readData(postJson("/api/v1/teacher/classes/" + classId
                + "/members/by-phone", owner.token, addTeacher));
        assertEquals("teacher", teacherAdded.path("type").asText());

        JsonNode ownerDetail = readData(getWithToken("/api/v1/teacher/classes/" + classId, owner.token));
        assertEquals(2, ownerDetail.path("teachers").size());
        assertTrue(ownerDetail.path("owner").asBoolean());
        assertFalse(ownerDetail.path("teachers").get(1).path("owner").asBoolean());

        JsonNode coClasses = readData(getWithToken("/api/v1/teacher/classes", coTeacher.token));
        assertEquals(1, coClasses.size());
        assertFalse(coClasses.get(0).path("owner").asBoolean());
        JsonNode coDetail = readData(getWithToken("/api/v1/teacher/classes/" + classId, coTeacher.token));
        assertEquals(2, coDetail.path("teachers").size());
        assertFalse(coDetail.path("owner").asBoolean());

        expectCode(putJson("/api/v1/teacher/classes/" + classId, coTeacher.token,
                objectMapper.createObjectNode().put("name", "协作班改名")), "14001");

        JsonNode homework = publish(owner.token, classId, firstLessonId, secondLessonId);
        long homeworkId = homework.path("id").asLong();
        JsonNode photo = uploadPhoto(student.token, homeworkId, "co-teacher.png", "image/png", png());
        assertEquals(1, photo.path("photos").size());
        readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/submit", student.token, null));

        JsonNode coTeacherView = readData(getWithToken("/api/v1/teacher/classes/" + classId
                + "/members/" + memberId + "/submissions", coTeacher.token));
        assertEquals("小明", coTeacherView.path("displayName").asText());
        assertEquals(1, coTeacherView.path("homeworks").size());
        assertEquals(2, coTeacherView.path("homeworks").get(0).path("read").path("lessons").size());

        JsonNode pending = readData(getWithToken("/api/v1/teacher/grading/pending?pageNum=1&pageSize=20",
                coTeacher.token));
        assertEquals(1, pending.size());
        assertEquals("小明", pending.get(0).path("studentName").asText());
        assertEquals("协作班", pending.get(0).path("className").asText());
        assertEquals(homeworkId, pending.get(0).path("homeworkId").asLong());
        assertEquals(memberId, pending.get(0).path("memberId").asLong());
        assertEquals(1, readData(getWithToken("/api/v1/teacher/grading/pending/count", coTeacher.token))
                .path("count").asInt());
        JsonNode writingDetail = readData(getWithToken("/api/v1/teacher/grading/" + homeworkId
                + "/members/" + memberId, coTeacher.token));
        assertEquals(1, writingDetail.path("writing").path("status").asInt());
        assertEquals(1, writingDetail.path("writing").path("photos").size());
        assertEquals("小明", writingDetail.path("studentName").asText());

        JsonNode graded = readData(putJson("/api/v1/teacher/homeworks/" + homeworkId + "/members/" + memberId
                + "/writing/grade", coTeacher.token, objectMapper.createObjectNode().put("passed", true)));
        assertEquals(2, graded.path("status").asInt());
        assertEquals(0, readData(getWithToken("/api/v1/teacher/grading/pending?pageNum=1&pageSize=20",
                coTeacher.token)).size());
        assertEquals(0, readData(getWithToken("/api/v1/teacher/grading/pending/count", coTeacher.token))
                .path("count").asInt());
        JsonNode summaries = readData(getWithToken("/api/v1/teacher/classes/" + classId
                + "/weekly-summaries?pageNum=1&pageSize=20", coTeacher.token));
        assertEquals(0, summaries.size());

        expectCode(putJson("/api/v1/teacher/homeworks/" + homeworkId + "/members/" + memberId
                + "/writing/grade", outsider.token,
                objectMapper.createObjectNode().put("passed", true)), "16001");

        expectCode(deleteWithToken("/api/v1/teacher/classes/" + classId + "/teachers/"
                + coTeacher.userId(), owner.token), "200");
        expectCode(putJson("/api/v1/teacher/homeworks/" + homeworkId + "/members/" + memberId
                + "/writing/grade", coTeacher.token,
                objectMapper.createObjectNode().put("passed", true)), "16001");
        expectCode(getWithToken("/api/v1/teacher/classes/" + classId + "/weekly-summaries"
                + "?pageNum=1&pageSize=20", coTeacher.token), "19001");
    }

    @Test
    void shouldValidateHomeworkPublishRules() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        Login otherTeacher = teacherLogin("13900000006");
        long lessonId = createPlainLesson(teacher.token, "Rules", List.of("I like apples."));
        long classId = createClass(teacher.token, "规则班");

        ObjectNode publish = objectMapper.createObjectNode();
        publish.putArray("classIds").add(classId);
        publish.putArray("lessons");
        publish.put("writingRequirement", "抄写单词");
        publish.put("dueAt", LocalDateTime.now().plusDays(1).withNano(0).toString());
        expectCode(postJson("/api/v1/teacher/homeworks", teacher.token, publish), "16003");

        publish.withArray("lessons").addObject().put("lessonId", lessonId);
        publish.withArray("lessons").addObject().put("lessonId", lessonId);
        expectCode(postJson("/api/v1/teacher/homeworks", teacher.token, publish), "16004");

        publish.withArray("lessons").removeAll();
        publish.withArray("lessons").addObject().put("lessonId", lessonId);
        publish.put("dueAt", LocalDateTime.now().minusDays(1).withNano(0).toString());
        expectCode(postJson("/api/v1/teacher/homeworks", teacher.token, publish), "16002");

        publish.put("dueAt", LocalDateTime.now().plusDays(1).withNano(0).toString());
        long homeworkId = readData(postJson("/api/v1/teacher/homeworks", teacher.token, publish))
                .path("id").asLong();
        ObjectNode update = objectMapper.createObjectNode();
        update.putArray("lessons").addObject().put("lessonId", lessonId);
        update.put("writingRequirement", "抄写两遍");
        update.put("dueAt", LocalDateTime.now().plusDays(2).withNano(0).toString());
        expectCode(putJson("/api/v1/teacher/homeworks/" + homeworkId, otherTeacher.token, update), "16001");
    }

    private void assertSnapshotAudioLink(String token, long homeworkId, long snapshotId, AudioLesson lesson)
            throws Exception {
        JsonNode link = readData(getWithToken("/api/v1/homeworks/" + homeworkId + "/lessons/" + snapshotId
                + "/audio", token));
        assertEquals(lesson.audioVersion(), link.path("audioVersion").asText());
        assertEquals("demo.wav", link.path("fileName").asText());
        assertEquals("audio/wav", link.path("contentType").asText());
        assertEquals(lesson.wav().length, link.path("size").asLong());
        assertTrue(link.path("expiresAt").asLong() > System.currentTimeMillis());
        assertTrue(link.path("url").asText().startsWith(STORAGE_PREFIX));
        mockMvc.perform(get(link.path("url").asText()))
                .andExpect(status().isOk())
                .andExpect(content().bytes(lesson.wav()));
    }

    private void assertListenCompleted(String token, long homeworkId, long snapshotId) throws Exception {
        ObjectNode listenBody = objectMapper.createObjectNode();
        listenBody.put("lessonSnapshotId", snapshotId);
        listenBody.put("positionMs", 2000);
        JsonNode listen = readData(postJson("/api/v1/homeworks/" + homeworkId + "/listen-progress", token,
                listenBody));
        assertTrue(listen.path("lesson").path("completed").asBoolean());
        assertEquals(2, listen.path("task").path("status").asInt());
    }

    private void assertReadFlow(String token, long homeworkId, long audioSnapshotId, long plainSnapshotId)
            throws Exception {
        JsonNode first = readData(postJson("/api/v1/homeworks/" + homeworkId + "/speech-results", token,
                speechBody(2, audioSnapshotId, 1, "I like apples.", 88, "apples.")));
        assertEquals(1, first.path("sentence").path("bestProblemCount").asInt());
        JsonNode improved = readData(postJson("/api/v1/homeworks/" + homeworkId + "/speech-results", token,
                speechBody(2, audioSnapshotId, 1, "I like apples.", 95, null)));
        assertEquals(0, improved.path("sentence").path("bestProblemCount").asInt());
        assertEquals(2, improved.path("sentence").path("attempts").asInt());
        evaluate(token, homeworkId, 2, audioSnapshotId, 2, "You are great.");
        evaluate(token, homeworkId, 2, plainSnapshotId, 1, "Good morning.");

        JsonNode results = readData(getWithToken("/api/v1/homeworks/" + homeworkId + "/tasks/2/results", token));
        assertEquals(1, results.path("task").path("status").asInt());
        assertEquals(3, results.path("task").path("attemptedSentences").asInt());
        JsonNode submitted = readData(postJson("/api/v1/homeworks/" + homeworkId + "/tasks/2/submit", token, null));
        assertEquals(2, submitted.path("task").path("status").asInt());
    }

    private void assertReciteFlow(String token, long homeworkId, long audioSnapshotId, long plainSnapshotId)
            throws Exception {
        evaluate(token, homeworkId, 3, audioSnapshotId, 1, "I like apples.");
        evaluate(token, homeworkId, 3, audioSnapshotId, 2, "You are great.");
        evaluate(token, homeworkId, 3, plainSnapshotId, 1, "Good morning.");
        JsonNode submitted = readData(postJson("/api/v1/homeworks/" + homeworkId + "/tasks/3/submit", token, null));
        assertEquals(2, submitted.path("task").path("status").asInt());
    }

    private void assertWritingFlow(String token, long homeworkId, long memberId, String teacherToken)
            throws Exception {
        JsonNode first = uploadPhoto(token, homeworkId, "writing.png", "image/png", png());
        assertEquals(1, first.path("photos").size());
        JsonNode photo = first.path("photos").get(0);
        assertTrue(photo.path("url").asText().startsWith(STORAGE_PREFIX));
        assertTrue(photo.path("expiresAt").asLong() > System.currentTimeMillis());
        mockMvc.perform(get(photo.path("url").asText()))
                .andExpect(status().isOk())
                .andExpect(content().bytes(png()));

        expectCode(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photo-uploads", token,
                photoUploadBody("note.txt", "text/plain", 10)), "16008");
        expectCode(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photo-uploads", token,
                photoUploadBody("big.png", "image/png", PHOTO_MAX_SIZE + 1)), "16008");

        for (int i = 2; i <= 6; i++) {
            assertEquals(i, uploadPhoto(token, homeworkId, "writing-" + i + ".png", "image/png", png())
                    .path("photos").size());
        }
        expectCode(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photo-uploads", token,
                photoUploadBody("extra.png", "image/png", png().length)), "16008");

        JsonNode submittedWriting = readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/submit",
                token, null));
        assertEquals(1, submittedWriting.path("status").asInt());
        JsonNode graded = readData(putJson("/api/v1/teacher/homeworks/" + homeworkId + "/members/" + memberId
                + "/writing/grade", teacherToken, objectMapper.createObjectNode().put("passed", true)));
        assertEquals(2, graded.path("status").asInt());
        assertEquals(2, readData(getWithToken("/api/v1/homeworks/" + homeworkId + "/writing", token))
                .path("status").asInt());
    }

    private void evaluate(String token, long homeworkId, int taskType, long snapshotId, int seq,
                          String referenceText) throws Exception {
        readData(postJson("/api/v1/homeworks/" + homeworkId + "/speech-results", token,
                speechBody(taskType, snapshotId, seq, referenceText, 90, null)));
    }

    private JsonNode publish(String token, long classId, long audioLessonId, long plainLessonId)
            throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.putArray("classIds").add(classId);
        ArrayNode lessons = body.putArray("lessons");
        lessons.addObject().put("lessonId", audioLessonId);
        lessons.addObject().put("lessonId", plainLessonId);
        body.put("writingRequirement", "用四线三格抄写单词，每词两遍。");
        body.put("dueAt", LocalDateTime.now().plusDays(5).withNano(0).toString());
        return readData(postJson("/api/v1/teacher/homeworks", token, body));
    }

    private String speechBody(int taskType, long snapshotId, int seq, String referenceText, int score,
                              String misreadWord) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("taskType", taskType);
        body.put("lessonSnapshotId", snapshotId);
        body.put("seq", seq);
        body.put("voiceId", "voice-" + seq);
        body.set("result", resultJson(referenceText, score, misreadWord));
        return body.toString();
    }

    /**
     * 构造腾讯云新版评测结果：参考词按空格切分并带 _序号 后缀，指定词用低准确度表达读错。
     */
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

    private JsonNode uploadPhoto(String token, long homeworkId, String fileName, String contentType, byte[] bytes)
            throws Exception {
        JsonNode grant = readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photo-uploads", token,
                photoUploadBody(fileName, contentType, bytes.length)));
        mockMvc.perform(put(grant.path("url").asText())
                        .contentType(MediaType.parseMediaType(contentType)).content(bytes))
                .andExpect(status().isOk());
        return readData(postJson("/api/v1/homeworks/" + homeworkId + "/writing/photos", token,
                objectMapper.createObjectNode().put("uploadToken", grant.path("uploadToken").asText())));
    }

    private String photoUploadBody(String fileName, String contentType, long size) {
        return objectMapper.createObjectNode()
                .put("fileName", fileName)
                .put("contentType", contentType)
                .put("size", size)
                .toString();
    }

    private AudioLesson createAudioLesson(String token, String title, List<String> sentences) throws Exception {
        long lessonId = createLesson(token, title, sentences);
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
        return new AudioLesson(lessonId, completed.path("audioVersion").asText(), wav);
    }

    private long createPlainLesson(String token, String title, List<String> sentences) throws Exception {
        return createLesson(token, title, sentences);
    }

    private long createLesson(String token, String title, List<String> sentences) throws Exception {
        long textbookId = readData(postJson("/api/v1/admin/textbooks", token,
                objectMapper.createObjectNode().put("grade", nextGrade--).put("semester", 1)))
                .path("id").asLong();
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", UNIT);
        body.put("title", title);
        body.put("content", String.join(" ", sentences));
        ArrayNode array = body.putArray("sentences");
        sentences.forEach(text -> array.addObject().put("text", text));
        return readData(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token, body))
                .path("id").asLong();
    }

    private long createClass(String token, String name) throws Exception {
        return readData(postJson("/api/v1/teacher/classes", token,
                objectMapper.createObjectNode().put("name", name))).path("id").asLong();
    }

    private String inviteCodeOf(String token, long classId) throws Exception {
        return readData(getWithToken("/api/v1/teacher/classes/" + classId, token))
                .path("inviteCode").asText();
    }

    private ResultActions postJson(String path, String token, Object body) throws Exception {
        var request = post(path).header(AUTH, bearer(token));
        return mockMvc.perform(body == null ? request : request.contentType(MediaType.APPLICATION_JSON)
                .content(body instanceof String text ? text : objectMapper.writeValueAsString(body)));
    }

    private ResultActions putJson(String path, String token, Object body) throws Exception {
        return mockMvc.perform(put(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    private ResultActions getWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(AUTH, bearer(token)));
    }

    private ResultActions deleteWithToken(String path, String token) throws Exception {
        return mockMvc.perform(delete(path).header(AUTH, bearer(token)));
    }

    private JsonNode readPage(String token, long classId, long pageNum, long pageSize) throws Exception {
        String json = mockMvc.perform(get("/api/v1/classes/" + classId + "/homeworks")
                        .header(AUTH, bearer(token))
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

    private record AudioLesson(long id, String audioVersion, byte[] wav) {
    }
}
