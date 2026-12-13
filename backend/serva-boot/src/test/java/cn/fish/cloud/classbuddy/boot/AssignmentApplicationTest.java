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
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 班级作业应用级测试：发布快照、可见性、读/背录音、改分、其它作业、附件、截止、
 * 教师班级视图、移出学生与删班。
 *
 * <p>教材内容使用 fixture 夹具（lessonId=1001：页 4 板块 3001/3002，页 5 板块 3003/3004），
 * 文件使用本地磁盘测试实现，评测结果由测试构造腾讯云新版 SDK 同结构 JSON。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssignmentApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String TEACHER_PHONE = "13800138041";

    private static final String STUDENT_PHONE = "13800138042";

    private static final String OTHER_STUDENT_PHONE = "13800138043";

    private static final String CO_TEACHER_PHONE = "13800138044";

    private static final String OUTSIDE_TEACHER_PHONE = "13800138045";

    private static final long LESSON_ID = 1001L;

    private static final long PAGE_FOUR_ID = 2004L;

    private static final long PAGE_FIVE_ID = 2005L;

    private static final long SECTION_A = 3001L;

    private static final long SECTION_B = 3002L;

    private static final long SECTION_C = 3003L;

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
    void shouldPublishAssignmentWithLessonSnapshots() throws Exception {
        Session session = setupClassWithStudent();
        String token = session.teacher().token();

        JsonNode lessons = readData(getWithToken("/api/v1/teacher/homeworks/lessons", token));
        assertEquals(1, lessons.size());
        assertEquals(LESSON_ID, lessons.get(0).path("lessonId").asLong());
        assertEquals("三年级上册", lessons.get(0).path("textbookName").asText());
        assertEquals(2, lessons.get(0).path("pageCount").asInt());
        assertEquals(4, lessons.get(0).path("sectionCount").asInt());

        JsonNode content = readData(getWithToken("/api/v1/teacher/homeworks/lessons/" + LESSON_ID, token));
        assertEquals(2, content.path("pages").size());
        assertEquals(SECTION_A, content.path("pages").get(0).path("sections").get(0).path("sourceSectionId").asLong());
        assertEquals(SECTION_C, content.path("pages").get(1).path("sections").get(0).path("sourceSectionId").asLong());
        assertEquals(2, content.path("pages").get(0).path("sections").size());
        assertEquals(2, content.path("pages").get(1).path("sections").size());

        JsonNode published = publish(session.classId(), token,
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false),
                        section(PAGE_FOUR_ID, SECTION_B, false, true)),
                80, 2, 80, List.of("认真", "书写工整"), "拍一张朗读照片",
                LocalDateTime.now().plusDays(3));

        assertEquals(2, published.path("sections").size());
        assertEquals(1, published.path("lessons").size());
        assertEquals(1, published.path("lessons").get(0).path("pages").size());
        JsonNode first = published.path("sections").get(0);
        assertEquals(SECTION_A, first.path("sourceSectionId").asLong());
        assertTrue(first.path("readEnabled").asBoolean());
        assertFalse(first.path("reciteEnabled").asBoolean());
        assertFalse(first.path("pageImageUrl").asText().isBlank());
        assertFalse(first.path("audioUrl").asText().isBlank());
        JsonNode second = published.path("sections").get(1);
        assertEquals(SECTION_B, second.path("sourceSectionId").asLong());
        assertFalse(second.path("readEnabled").asBoolean());
        assertTrue(second.path("reciteEnabled").asBoolean());
        assertFalse(second.path("pageImageUrl").asText().isBlank());
        assertFalse(second.path("audioUrl").asText().isBlank());

        assertEquals(80, published.path("readScoreLine").asInt());
        assertEquals(2, published.path("readValidCount").asInt());
        assertEquals(80, published.path("reciteScoreLine").asInt());
        assertEquals("拍一张朗读照片", published.path("otherDescription").asText());
        assertEquals(2, published.path("otherTags").size());
        assertEquals("认真", published.path("otherTags").get(0).asText());
        assertEquals(2, count("SELECT COUNT(*) FROM cs_assignment_tag WHERE assignment_id = ?",
                published.path("id").asLong()));
    }

    @Test
    void shouldBackfillAudioWhenUpdatingAssignment() throws Exception {
        Session session = setupClassWithStudent();
        String token = session.teacher().token();
        JsonNode published = publish(session.classId(), token,
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        long sectionSnapshotId = published.path("sections").get(0).path("id").asLong();
        jdbcTemplate.update("UPDATE cs_assignment_section SET audio_file_id = NULL, audio_file_name = NULL, "
                + "audio_content_type = NULL, audio_size = NULL, audio_duration_ms = NULL, "
                + "sentence_snapshot = '[]' WHERE id = ?", sectionSnapshotId);

        ObjectNode update = objectMapper.createObjectNode();
        update.putArray("sections").add(section(PAGE_FOUR_ID, SECTION_A, true, false));
        update.put("readScoreLine", 80);
        update.put("readValidCount", 1);
        update.put("reciteScoreLine", 80);
        update.put("otherDescription", "");
        update.putArray("otherTags");
        update.put("dueAt", LocalDateTime.now().plusDays(3).toString());

        JsonNode updated = readData(putJson("/api/v1/teacher/homeworks/" + assignmentId, token, update.toString()));
        JsonNode section = updated.path("sections").get(0);
        assertTrue(section.path("hasAudio").asBoolean());
        assertFalse(section.path("audioUrl").asText().isBlank());
        assertEquals(19000, section.path("audioDurationMs").asInt());
        assertTrue(section.path("hasSentenceTiming").asBoolean());
    }

    @Test
    void shouldValidatePublishRequest() throws Exception {
        Session session = setupClassWithStudent();
        String token = session.teacher().token();

        ObjectNode noSections = objectMapper.createObjectNode();
        noSections.putArray("classIds").add(session.classId());
        noSections.put("dueAt", LocalDateTime.now().plusDays(3).toString());
        expectCode(postJson("/api/v1/teacher/homeworks", token, noSections.toString()), "16016");

        Login otherTeacher = teacherLogin(OUTSIDE_TEACHER_PHONE);
        long otherClassId = createClass(otherTeacher.token(), "别的班级");
        expectCode(postJson("/api/v1/teacher/homeworks", token,
                publishBody(otherClassId, List.of(section(PAGE_FOUR_ID, SECTION_A, true, false))).toString()),
                "14001");

        Login coTeacher = teacherLogin(CO_TEACHER_PHONE);
        addTeacher(token, session.classId(), CO_TEACHER_PHONE);
        expectCode(postJson("/api/v1/teacher/homeworks", coTeacher.token(),
                publishBody(session.classId(), List.of(section(PAGE_FOUR_ID, SECTION_A, true, false))).toString()),
                "14001");

        ObjectNode sixTags = publishBody(session.classId(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)));
        ArrayNode tags = sixTags.putArray("otherTags");
        for (int i = 1; i <= 6; i++) {
            tags.add("标签" + i);
        }
        expectCode(postJson("/api/v1/teacher/homeworks", token, sixTags.toString()), "16020");

        ObjectNode longDescription = publishBody(session.classId(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)));
        longDescription.put("otherDescription", "x".repeat(501));
        expectCode(postJson("/api/v1/teacher/homeworks", token, longDescription.toString()), "16021");
    }

    @Test
    void shouldHideAssignmentsFromStudentsJoiningAfterPublish() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        long classId = createClass(teacher.token(), "六年级二班");
        Login early = login(STUDENT_PHONE);
        addStudent(teacher.token(), classId, STUDENT_PHONE, "早加入");

        JsonNode first = publish(classId, teacher.token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));

        JsonNode earlyOverview = readData(getWithToken("/api/v1/homeworks/overview", early.token()));
        assertEquals(1, earlyOverview.path("items").size());
        assertEquals(first.path("id").asLong(), earlyOverview.path("items").get(0).path("assignmentId").asLong());
        assertEquals(classId, earlyOverview.path("items").get(0).path("classId").asLong());
        assertEquals(1, earlyOverview.path("classes").size());

        Thread.sleep(20);
        Login late = login(OTHER_STUDENT_PHONE);
        addStudent(teacher.token(), classId, OTHER_STUDENT_PHONE, "晚加入");
        JsonNode lateOverview = readData(getWithToken("/api/v1/homeworks/overview", late.token()));
        assertEquals(0, lateOverview.path("items").size());

        Thread.sleep(20);
        JsonNode second = publish(classId, teacher.token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        JsonNode lateAgain = readData(getWithToken("/api/v1/homeworks/overview", late.token()));
        assertEquals(1, lateAgain.path("items").size());
        assertEquals(second.path("id").asLong(), lateAgain.path("items").get(0).path("assignmentId").asLong());
        assertNotEquals(first.path("id").asLong(), second.path("id").asLong());
    }

    @Test
    void shouldSubmitReadRecordingsAndTrackValidCount() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false),
                        section(PAGE_FOUR_ID, SECTION_B, false, true)),
                80, 2, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        long readSectionId = snapshotSectionId(published, SECTION_A);

        JsonNode detail = readData(getWithToken("/api/v1/homeworks/" + assignmentId, session.student().token()));
        assertEquals(2, detail.path("sections").size());
        assertEquals(1, detail.path("lessons").size());
        assertEquals(1, detail.path("lessons").get(0).path("pages").size());
        assertEquals(0, detail.path("sections").get(0).path("myReadValidCount").asInt());
        assertFalse(detail.path("readCompleted").asBoolean());
        assertFalse(detail.path("reciteCompleted").asBoolean());

        JsonNode first = submitRecording(session.student().token(), assignmentId, readSectionId, 1, 85);
        assertEquals(1, first.path("readValidCount").asInt());
        assertEquals(2, first.path("readRequiredCount").asInt());
        assertFalse(first.path("readCompleted").asBoolean());
        assertEquals(85, first.path("recording").path("currentScore").asInt());
        assertFalse(first.path("report").path("sentences").isEmpty());
        assertFalse(first.path("report").path("sentences").get(0).path("phones").isEmpty());

        JsonNode second = submitRecording(session.student().token(), assignmentId, readSectionId, 1, 88);
        assertEquals(2, second.path("readValidCount").asInt());
        assertTrue(second.path("readCompleted").asBoolean());

        JsonNode third = submitRecording(session.student().token(), assignmentId, readSectionId, 1, 75);
        assertEquals(2, third.path("readValidCount").asInt());
        assertTrue(third.path("readCompleted").asBoolean());

        JsonNode latest = readData(getWithToken("/api/v1/homeworks/" + assignmentId, session.student().token()));
        assertEquals(2, latest.path("sections").get(0).path("myReadValidCount").asInt());
        assertTrue(latest.path("sections").get(0).path("myReadCompleted").asBoolean());
        assertTrue(latest.path("readCompleted").asBoolean());
    }

    @Test
    void shouldAllowTeacherToOverrideRecordingScore() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        long readSectionId = snapshotSectionId(published, SECTION_A);

        JsonNode submitted = submitRecording(session.student().token(), assignmentId, readSectionId, 1, 85);
        assertEquals(1, submitted.path("readValidCount").asInt());
        long recordingId = submitted.path("recording").path("id").asLong();
        String reportBefore = jdbcTemplate.queryForObject(
                "SELECT report_json FROM cs_assignment_recording WHERE id = ?", String.class, recordingId);

        JsonNode updated = readData(putJson("/api/v1/teacher/classes/" + session.classId()
                        + "/assignments/" + assignmentId + "/recordings/" + recordingId + "/score",
                session.teacher().token(), "{\"score\":70}"));
        assertEquals(70, updated.path("currentScore").asInt());
        assertEquals(70, updated.path("teacherScore").asInt());
        assertFalse(updated.path("passed").asBoolean());

        String reportAfter = jdbcTemplate.queryForObject(
                "SELECT report_json FROM cs_assignment_recording WHERE id = ?", String.class, recordingId);
        assertEquals(reportBefore, reportAfter);

        JsonNode detail = readData(getWithToken("/api/v1/homeworks/" + assignmentId, session.student().token()));
        assertEquals(0, detail.path("sections").get(0).path("myReadValidCount").asInt());
        assertFalse(detail.path("sections").get(0).path("myReadCompleted").asBoolean());
        assertFalse(detail.path("readCompleted").asBoolean());
    }

    @Test
    void shouldSubmitRecitationAndReflectTeacherOverride() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_B, false, true)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        long reciteSectionId = snapshotSectionId(published, SECTION_B);

        JsonNode submitted = submitRecording(session.student().token(), assignmentId, reciteSectionId, 2, 85);
        assertTrue(submitted.path("recitePassed").asBoolean());
        long recordingId = submitted.path("recording").path("id").asLong();

        JsonNode updated = readData(putJson("/api/v1/teacher/classes/" + session.classId()
                        + "/assignments/" + assignmentId + "/recordings/" + recordingId + "/score",
                session.teacher().token(), "{\"score\":70}"));
        assertEquals(70, updated.path("currentScore").asInt());
        assertFalse(updated.path("passed").asBoolean());

        JsonNode detail = readData(getWithToken("/api/v1/homeworks/" + assignmentId, session.student().token()));
        assertFalse(detail.path("sections").get(0).path("myRecitePassed").asBoolean());
        assertFalse(detail.path("reciteCompleted").asBoolean());
    }

    @Test
    void shouldSubmitGradeAndResubmitOtherAssignment() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "写一段自我介绍", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        String studentToken = session.student().token();

        JsonNode initial = readData(getWithToken("/api/v1/homeworks/" + assignmentId + "/other", studentToken));
        assertEquals(0, initial.path("status").asInt());
        assertEquals("", initial.path("note").asText());

        JsonNode submitted = readData(postJson("/api/v1/homeworks/" + assignmentId + "/other/submit",
                studentToken, "{\"note\":\"\"}"));
        assertEquals(1, submitted.path("status").asInt());

        JsonNode graded = readData(putJson("/api/v1/teacher/classes/" + session.classId()
                        + "/assignments/" + assignmentId + "/students/" + session.student().userId()
                        + "/other/grade", session.teacher().token(), "{\"passed\":true,\"score\":90}"));
        assertEquals(2, graded.path("status").asInt());
        assertEquals(90, graded.path("manualScore").asInt());

        JsonNode studentView = readData(getWithToken("/api/v1/homeworks/" + assignmentId + "/other",
                studentToken));
        assertEquals(2, studentView.path("status").asInt());
        assertEquals(90, studentView.path("manualScore").asInt());

        JsonNode resubmitted = readData(postJson("/api/v1/homeworks/" + assignmentId + "/other/submit",
                studentToken, "{\"note\":\"重新提交\"}"));
        assertEquals(1, resubmitted.path("status").asInt());
        assertTrue(resubmitted.path("manualScore").isNull());
        assertEquals("重新提交", resubmitted.path("note").asText());
    }

    @Test
    void shouldUploadDeleteOtherFilesAndEnforceLimit() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        String studentToken = session.student().token();

        JsonNode withFile = uploadOtherFile(assignmentId, studentToken, "a.png", "image/png",
                "data".getBytes(StandardCharsets.UTF_8));
        assertEquals(1, withFile.path("files").size());
        JsonNode firstFile = withFile.path("files").get(0);
        assertEquals("a.png", firstFile.path("fileName").asText());
        assertEquals("image/png", firstFile.path("contentType").asText());
        assertFalse(firstFile.path("url").asText().isBlank());

        JsonNode deleted = readData(deleteWithToken("/api/v1/homeworks/" + assignmentId
                + "/other/files/" + firstFile.path("id").asLong(), studentToken));
        assertEquals(0, deleted.path("files").size());

        for (int i = 0; i < 5; i++) {
            JsonNode result = uploadOtherFile(assignmentId, studentToken, "b" + i + ".png", "image/png",
                    "data".getBytes(StandardCharsets.UTF_8));
            assertEquals(i + 1, result.path("files").size());
        }

        ObjectNode request = objectMapper.createObjectNode()
                .put("fileName", "sixth.png")
                .put("contentType", "image/png")
                .put("size", 4);
        expectCode(postJson("/api/v1/homeworks/" + assignmentId + "/other/uploads", studentToken,
                request.toString()), "16029");

        JsonNode other = readData(getWithToken("/api/v1/homeworks/" + assignmentId + "/other", studentToken));
        assertEquals(5, other.path("files").size());
    }

    @Test
    void shouldRejectOtherSubmitAfterDeadline() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        String studentToken = session.student().token();

        JsonNode submitted = readData(postJson("/api/v1/homeworks/" + assignmentId + "/other/submit",
                studentToken, "{\"note\":\"已提交\"}"));
        assertEquals(1, submitted.path("status").asInt());

        jdbcTemplate.update("UPDATE cs_assignment SET due_at = ? WHERE id = ?",
                Timestamp.valueOf(LocalDateTime.now().minusDays(1)), assignmentId);

        expectCode(postJson("/api/v1/homeworks/" + assignmentId + "/other/submit", studentToken,
                "{\"note\":\"迟到\"}"), "16028");

        JsonNode other = readData(getWithToken("/api/v1/homeworks/" + assignmentId + "/other", studentToken));
        assertEquals(1, other.path("status").asInt());
        assertEquals("已提交", other.path("note").asText());
        assertTrue(other.path("deadlinePassed").asBoolean());
        assertFalse(other.path("canModify").asBoolean());
    }

    @Test
    void shouldShowClassAssignmentStatsAndAllowCoTeacher() throws Exception {
        Session session = setupClassWithStudent();
        String teacherToken = session.teacher().token();
        JsonNode published = publish(session.classId(), teacherToken,
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false),
                        section(PAGE_FOUR_ID, SECTION_B, false, true)),
                80, 1, 80, List.of("认真"), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();
        String studentToken = session.student().token();
        submitRecording(studentToken, assignmentId, snapshotSectionId(published, SECTION_A), 1, 85);
        submitRecording(studentToken, assignmentId, snapshotSectionId(published, SECTION_B), 2, 85);
        readData(postJson("/api/v1/homeworks/" + assignmentId + "/other/submit", studentToken,
                "{\"note\":\"done\"}"));

        JsonNode summaries = readData(getWithToken("/api/v1/teacher/classes/" + session.classId()
                + "/assignments", teacherToken));
        assertEquals(1, summaries.size());
        JsonNode summary = summaries.get(0);
        assertEquals(assignmentId, summary.path("id").asLong());
        assertEquals(1, summary.path("studentCount").asInt());
        assertEquals(1, summary.path("readCompletedCount").asInt());
        assertEquals(1, summary.path("reciteCompletedCount").asInt());
        assertEquals(1, summary.path("otherSubmittedCount").asInt());
        assertEquals(1, summary.path("tags").size());

        JsonNode studentList = readData(getWithToken("/api/v1/teacher/classes/" + session.classId()
                + "/assignments/" + assignmentId + "/students", teacherToken));
        assertEquals(1, studentList.path("students").size());
        JsonNode row = studentList.path("students").get(0);
        assertEquals(session.student().userId(), row.path("userId").asLong());
        assertEquals(1, row.path("readSectionDone").asInt());
        assertEquals(1, row.path("readSectionTotal").asInt());
        assertEquals(1, row.path("reciteSectionDone").asInt());
        assertEquals(1, row.path("reciteSectionTotal").asInt());
        assertEquals(1, row.path("otherStatus").asInt());
        assertFalse(row.path("pending").asBoolean());

        JsonNode studentDetail = readData(getWithToken("/api/v1/teacher/classes/" + session.classId()
                + "/assignments/" + assignmentId + "/students/" + session.student().userId(), teacherToken));
        assertEquals(2, studentDetail.path("sections").size());
        assertEquals(1, studentDetail.path("sections").get(0).path("recordings").size());
        assertEquals(1, studentDetail.path("sections").get(1).path("recordings").size());
        assertEquals(1, studentDetail.path("other").path("status").asInt());

        Login coTeacher = teacherLogin(CO_TEACHER_PHONE);
        addTeacher(teacherToken, session.classId(), CO_TEACHER_PHONE);
        JsonNode coView = readData(getWithToken("/api/v1/teacher/classes/" + session.classId()
                + "/assignments", coTeacher.token()));
        assertEquals(1, coView.size());

        Login outsider = teacherLogin(OUTSIDE_TEACHER_PHONE);
        expectCode(getWithToken("/api/v1/teacher/classes/" + session.classId() + "/assignments",
                outsider.token()), "14001");
    }

    @Test
    void shouldRemoveMemberAndRevokeAssignmentAccess() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();

        JsonNode before = readData(getWithToken("/api/v1/teacher/classes/" + session.classId()
                + "/assignments/" + assignmentId + "/students", session.teacher().token()));
        assertEquals(1, before.path("students").size());

        ResultActions deleted = deleteWithToken("/api/v1/teacher/classes/" + session.classId()
                + "/members/" + session.memberId(), session.teacher().token());
        assertEquals("200", readCode(deleted));

        JsonNode after = readData(getWithToken("/api/v1/teacher/classes/" + session.classId()
                + "/assignments/" + assignmentId + "/students", session.teacher().token()));
        assertEquals(0, after.path("students").size());

        expectCode(getWithToken("/api/v1/homeworks/" + assignmentId, session.student().token()), "16014");

        JsonNode overview = readData(getWithToken("/api/v1/homeworks/overview", session.student().token()));
        assertEquals(0, overview.path("items").size());
        assertEquals(0, overview.path("classes").size());
    }

    @Test
    void shouldDeleteClassSoftlyAndKeepAssignment() throws Exception {
        Session session = setupClassWithStudent();
        JsonNode published = publish(session.classId(), session.teacher().token(),
                List.of(section(PAGE_FOUR_ID, SECTION_A, true, false)),
                80, 1, 80, List.of(), "", LocalDateTime.now().plusDays(3));
        long assignmentId = published.path("id").asLong();

        assertEquals("200", readCode(deleteWithToken("/api/v1/teacher/classes/" + session.classId(),
                session.teacher().token())));

        Integer relationDeleted = jdbcTemplate.queryForObject(
                "SELECT deleted FROM cs_assignment_class WHERE assignment_id = ? AND class_id = ?",
                Integer.class, assignmentId, session.classId());
        Integer assignmentDeleted = jdbcTemplate.queryForObject(
                "SELECT deleted FROM cs_assignment WHERE id = ?", Integer.class, assignmentId);
        assertEquals(1, relationDeleted);
        assertEquals(0, assignmentDeleted);

        JsonNode overview = readData(getWithToken("/api/v1/homeworks/overview", session.student().token()));
        assertEquals(0, overview.path("items").size());
        assertEquals(0, overview.path("classes").size());

        expectCode(getWithToken("/api/v1/teacher/classes/" + session.classId(), session.teacher().token()),
                "14001");
    }

    private Session setupClassWithStudent() throws Exception {
        Login teacher = teacherLogin(TEACHER_PHONE);
        long classId = createClass(teacher.token(), "六年级一班");
        Login student = login(STUDENT_PHONE);
        long memberId = addStudent(teacher.token(), classId, STUDENT_PHONE, "小明");
        return new Session(teacher, student, classId, memberId);
    }

    private ObjectNode section(long pageId, long sectionId, boolean read, boolean recite) {
        ObjectNode section = objectMapper.createObjectNode();
        section.put("lessonId", LESSON_ID);
        section.put("pageId", pageId);
        section.put("sectionId", sectionId);
        section.put("read", read);
        section.put("recite", recite);
        return section;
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

    private JsonNode publish(long classId, String token, List<ObjectNode> sections, int readScoreLine,
                             int readValidCount, int reciteScoreLine, List<String> tags, String description,
                             LocalDateTime dueAt) throws Exception {
        ObjectNode body = publishBody(classId, sections);
        body.put("readScoreLine", readScoreLine);
        body.put("readValidCount", readValidCount);
        body.put("reciteScoreLine", reciteScoreLine);
        ArrayNode tagArray = body.putArray("otherTags");
        tags.forEach(tagArray::add);
        body.put("otherDescription", description);
        body.put("dueAt", dueAt.toString());
        return readData(postJson("/api/v1/teacher/homeworks", token, body.toString()));
    }

    private long createClass(String token, String name) throws Exception {
        return readData(postJson("/api/v1/teacher/classes", token,
                objectMapper.createObjectNode().put("name", name).toString())).path("id").asLong();
    }

    private long addStudent(String token, long classId, String phone, String displayName) throws Exception {
        ObjectNode body = objectMapper.createObjectNode().put("phone", phone).put("displayName", displayName);
        JsonNode data = readData(postJson("/api/v1/teacher/classes/" + classId + "/members/by-phone",
                token, body.toString()));
        assertEquals("student", data.path("type").asText());
        return data.path("member").path("id").asLong();
    }

    private void addTeacher(String token, long classId, String phone) throws Exception {
        JsonNode data = readData(postJson("/api/v1/teacher/classes/" + classId + "/members/by-phone",
                token, objectMapper.createObjectNode().put("phone", phone).toString()));
        assertEquals("teacher", data.path("type").asText());
    }

    private JsonNode uploadOtherFile(long assignmentId, String token, String fileName, String contentType,
                                     byte[] bytes) throws Exception {
        ObjectNode request = objectMapper.createObjectNode()
                .put("fileName", fileName)
                .put("contentType", contentType)
                .put("size", bytes.length);
        JsonNode grant = readData(postJson("/api/v1/homeworks/" + assignmentId + "/other/uploads", token,
                request.toString()));
        assertEquals("PUT", grant.path("method").asText());
        assertTrue(grant.path("url").asText().startsWith("/api/v1/storage/"));
        mockMvc.perform(put(grant.path("url").asText())
                        .contentType(MediaType.parseMediaType(contentType))
                        .content(bytes))
                .andExpect(status().isOk());
        ObjectNode complete = objectMapper.createObjectNode().put("uploadToken", grant.path("uploadToken").asText());
        return readData(postJson("/api/v1/homeworks/" + assignmentId + "/other/files", token,
                complete.toString()));
    }

    private JsonNode submitRecording(String token, long assignmentId, long sectionId, int mode, int score)
            throws Exception {
        return readData(postJson("/api/v1/homeworks/" + assignmentId + "/sections/" + sectionId
                + "/recordings", token, recordingBody(mode, score).toString()));
    }

    /**
     * 构造腾讯云新版 SDK 同结构评测结果：逐句、逐词与音素齐全。
     */
    private ObjectNode recordingBody(int mode, int score) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("mode", mode);
        ObjectNode result = body.putObject("result");
        result.put("SuggestedScore", score);
        result.put("PronAccuracy", 0.85);
        result.put("PronFluency", 0.9);
        result.put("PronCompletion", 0.95);
        ObjectNode sentence = result.putArray("SentenceInfo").addObject();
        sentence.put("Sentence", "Hello! I'm Miss Wu.");
        sentence.put("PronAccuracy", 0.85);
        sentence.putArray("PhoneInfos").addObject()
                .put("Phone", "h").put("PronAccuracy", 0.8).put("Stress", 1);
        ObjectNode sentenceWord = sentence.putArray("Words").addObject();
        sentenceWord.put("Word", "Hello");
        sentenceWord.put("ReferenceWord", "Hello_1");
        sentenceWord.put("PronAccuracy", 0.9);
        sentenceWord.put("MatchTag", 0);
        sentenceWord.putArray("PhoneInfos").addObject()
                .put("Phone", "h").put("PronAccuracy", 0.8).put("Stress", 1);
        ObjectNode word = result.putArray("Words").addObject();
        word.put("Word", "Hello");
        word.put("ReferenceWord", "Hello_1");
        word.put("PronAccuracy", 0.9);
        word.put("MatchTag", 0);
        word.putArray("PhoneInfos").addObject()
                .put("Phone", "h").put("PronAccuracy", 0.8).put("Stress", 1);
        return body;
    }

    private long snapshotSectionId(JsonNode assignment, long sourceSectionId) {
        for (JsonNode section : assignment.path("sections")) {
            if (section.path("sourceSectionId").asLong() == sourceSectionId) {
                return section.path("id").asLong();
            }
        }
        throw new IllegalStateException("未找到来源板块：" + sourceSectionId);
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private ResultActions postJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(post(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(put(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions getWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(AUTH, bearer(token)));
    }

    private ResultActions deleteWithToken(String path, String token) throws Exception {
        return mockMvc.perform(delete(path).header(AUTH, bearer(token)));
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

    private record Session(Login teacher, Login student, long classId, long memberId) {
    }
}
