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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 朗读课本应用级测试：管理员权限、课本/课文 CRUD、校验错误码、示范音频定位与 Range 流。
 *
 * <p>使用 H2 内存库（PostgreSQL 兼容模式）与 MockMvc，不依赖外部数据库与转码工具；
 * 音频素材由测试内合成 16kHz/16bit/单声道 WAV。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReadingTextbookApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final int SAMPLE_RATE = 16000;

    private static final double TONE_AMPLITUDE = 12000.0;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM cs_lesson_sentence");
        jdbcTemplate.update("DELETE FROM cs_lesson");
        jdbcTemplate.update("DELETE FROM cs_textbook");
        jdbcTemplate.update("DELETE FROM cs_reading_record");
    }

    @Test
    void shouldEnforceAdminGuardAndCrudTextbooks() throws Exception {
        Login user = login("13800138011");
        mockMvc.perform(get("/api/v1/admin/textbooks").header(AUTH, bearer(user.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("11003"));

        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1 WHERE id = ?", user.userId());
        long firstId = createTextbook(user.token(), 1, 1);
        expectCode(postJson("/api/v1/admin/textbooks", user.token(), "{\"grade\":1,\"semester\":1}"), "15002");
        expectCode(postJson("/api/v1/admin/textbooks", user.token(), "{\"grade\":7,\"semester\":1}"), "15003");
        expectCode(postJson("/api/v1/admin/textbooks", user.token(), "{\"grade\":1,\"semester\":3}"), "15003");

        mockMvc.perform(get("/api/v1/textbooks").header(AUTH, bearer(user.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("一年级上册"))
                .andExpect(jsonPath("$.data[0].unitCount").value(0))
                .andExpect(jsonPath("$.data[0].lessonCount").value(0));

        mockMvc.perform(put("/api/v1/admin/textbooks/" + firstId).header(AUTH, bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":2,\"semester\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.name").value("二年级下册"));

        long secondId = createTextbook(user.token(), 3, 1);
        expectCode(putJson("/api/v1/admin/textbooks/" + secondId, user.token(),
                "{\"grade\":2,\"semester\":2}"), "15002");
        expectCode(mockMvc.perform(delete("/api/v1/admin/textbooks/" + firstId)
                .header(AUTH, bearer(user.token()))), "200");
        JsonNode list = readData(getWithToken("/api/v1/textbooks", user.token()));
        assertEquals(1, list.size());
        assertEquals(String.valueOf(secondId), list.get(0).path("id").asText());

        long rebuiltId = createTextbook(user.token(), 2, 2);
        assertNotEquals(firstId, rebuiltId);
        assertEquals(2, readData(getWithToken("/api/v1/textbooks", user.token())).size());
    }

    @Test
    void shouldManageLessonsWithOrderingAndValidation() throws Exception {
        Login admin = adminLogin("13800138012");
        long textbookId = createTextbook(admin.token(), 3, 1);
        List<String> texts = List.of("Hello, I am Tom.", "How are you?", "I am fine.", "Thank you.",
                "This is my friend.", "Nice to meet you.", "Good morning.", "Goodbye.");
        JsonNode lesson = createLesson(admin.token(), textbookId, "Unit 1", "Hello", String.join(" ", texts), texts);
        long lessonId = lesson.path("id").asLong();
        assertEquals(8, lesson.path("sentences").size());
        assertFalse(lesson.path("audioReady").asBoolean());
        createLesson(admin.token(), textbookId, "Unit 1", "Second", "text", texts.subList(0, 2));
        createLesson(admin.token(), textbookId, "Unit 2", "Third", "text", texts.subList(0, 1));
        assertLessonDetail(admin.token(), textbookId, lessonId, texts);
        assertLessonValidation(admin.token(), textbookId);
        JsonNode originalSentences = lesson.path("sentences");
        JsonNode updated = mergeAndSplitLesson(admin.token(), lessonId, lesson);
        assertEquals(7, updated.path("sentenceCount").asInt());
        assertEquals(7, updated.path("sentences").size());
        assertEquals("Hello, I am Tom. How are you?", updated.path("sentences").get(0).path("text").asText());
        assertEquals("friend.", updated.path("sentences").get(3).path("text").asText());
        for (int i = 0; i < 7; i++) {
            assertEquals(i + 1, updated.path("sentences").get(i).path("seq").asInt());
        }
        assertEquals(originalSentences.get(7).path("id").asText(),
                updated.path("sentences").get(6).path("id").asText());
        assertNotEquals(originalSentences.get(1).path("id").asText(),
                updated.path("sentences").get(0).path("id").asText());
        mockMvc.perform(get("/api/v1/lessons/" + lessonId).header(AUTH, bearer(admin.token())))
                .andExpect(jsonPath("$.data.sentenceCount").value(7))
                .andExpect(jsonPath("$.data.sentences.length()").value(7))
                .andExpect(jsonPath("$.data.sentences[6].seq").value(7));
    }

    @Test
    void shouldAcceptLessonWithUpToThreeHundredSentences() throws Exception {
        Login admin = adminLogin("13800138016");
        long textbookId = createTextbook(admin.token(), 6, 1);
        List<String> texts = new ArrayList<>(java.util.Collections.nCopies(225, "Hello."));
        JsonNode lesson = createLesson(admin.token(), textbookId, "Unit 1", "Large",
                String.join(" ", texts), texts);
        assertEquals(225, lesson.path("sentenceCount").asInt());
        assertEquals(225, lesson.path("sentences").size());
    }

    @Test
    void shouldUploadAudioAndServeRanges() throws Exception {
        Login admin = adminLogin("13800138013");
        long textbookId = createTextbook(admin.token(), 4, 1);
        List<String> texts = List.of("Hello there.", "How are you?", "Fine.");
        long lessonId = createLesson(admin.token(), textbookId, "Unit 1", "Audio",
                "Hello there. How are you? Fine.", texts).path("id").asLong();
        long silentLessonId = createLesson(admin.token(), textbookId, "Unit 1", "NoAudio", "text",
                List.of("One.")).path("id").asLong();
        byte[] wav = wavWithPauses();
        JsonNode uploaded = uploadAndAssertAudio(admin.token(), lessonId, wav);
        int durationMs = uploaded.path("audioDurationMs").asInt();
        assertInvalidAudioRequests(admin.token(), lessonId, silentLessonId);
        assertRangeResponses(admin.token(), lessonId, wav);
        assertInvalidTimings(admin.token(), lessonId, uploaded, durationMs);
        JsonNode saved = saveValidTimings(admin.token(), lessonId, uploaded, durationMs);
        assertTimingPreservedAfterLessonUpdate(admin.token(), lessonId, saved, durationMs);
    }

    @Test
    void shouldHideDeletedContentFromStudents() throws Exception {
        Login admin = adminLogin("13800138014");
        Login student = login("13800138015");
        long textbookId = createTextbook(admin.token(), 5, 2);
        JsonNode lesson = createLesson(admin.token(), textbookId, "Unit 1", "One", "One.", List.of("One."));
        JsonNode other = createLesson(admin.token(), textbookId, "Unit 2", "Two", "Two.", List.of("Two."));
        long lessonId = lesson.path("id").asLong();
        long otherId = other.path("id").asLong();

        mockMvc.perform(get("/api/v1/textbooks").header(AUTH, bearer(student.token())))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("五年级下册"));
        mockMvc.perform(get("/api/v1/lessons/" + lessonId).header(AUTH, bearer(student.token())))
                .andExpect(jsonPath("$.data.sentences.length()").value(1));

        expectCode(mockMvc.perform(delete("/api/v1/admin/lessons/" + lessonId)
                .header(AUTH, bearer(admin.token()))), "200");
        expectCode(getWithToken("/api/v1/lessons/" + lessonId, student.token()), "15004");

        expectCode(mockMvc.perform(delete("/api/v1/admin/textbooks/" + textbookId)
                .header(AUTH, bearer(admin.token()))), "200");
        mockMvc.perform(get("/api/v1/textbooks").header(AUTH, bearer(student.token())))
                .andExpect(jsonPath("$.data.length()").value(0));
        expectCode(getWithToken("/api/v1/textbooks/" + textbookId + "/lessons", student.token()), "15001");
        expectCode(getWithToken("/api/v1/lessons/" + otherId, student.token()), "15004");
    }

    private void assertLessonDetail(String token, long textbookId, long lessonId, List<String> texts) throws Exception {
        mockMvc.perform(get("/api/v1/lessons/" + lessonId).header(AUTH, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.textbookName").value("三年级上册"))
                .andExpect(jsonPath("$.data.sentences.length()").value(8))
                .andExpect(jsonPath("$.data.sentences[0].seq").value(1))
                .andExpect(jsonPath("$.data.sentences[0].text").value(texts.get(0)))
                .andExpect(jsonPath("$.data.sentences[7].seq").value(8))
                .andExpect(jsonPath("$.data.sentences[7].text").value(texts.get(7)));
        mockMvc.perform(get("/api/v1/textbooks/" + textbookId + "/lessons").header(AUTH, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("三年级上册"))
                .andExpect(jsonPath("$.data.unitCount").value(2))
                .andExpect(jsonPath("$.data.lessonCount").value(3))
                .andExpect(jsonPath("$.data.lessons.length()").value(3))
                .andExpect(jsonPath("$.data.lessons[0].unitSort").value(1))
                .andExpect(jsonPath("$.data.lessons[1].unitSort").value(1))
                .andExpect(jsonPath("$.data.lessons[2].unitSort").value(2));
    }

    private void assertLessonValidation(String token, long textbookId) throws Exception {
        assertEquals("15005", lessonCode(token, textbookId, lessonBody(" ", "T", "C", List.of("S"))));
        assertEquals("15005", lessonCode(token, textbookId, lessonBody("u".repeat(51), "T", "C", List.of("S"))));
        assertEquals("15006", lessonCode(token, textbookId, lessonBody("Unit 1", " ", "C", List.of("S"))));
        assertEquals("15007", lessonCode(token, textbookId, lessonBody("Unit 1", "T", " ", List.of("S"))));
        assertEquals("15007", lessonCode(token, textbookId, lessonBody("Unit 1", "T", "C", List.of())));
        assertEquals("15007", lessonCode(token, textbookId, lessonBody("Unit 1", "T", "C",
                new ArrayList<>(java.util.Collections.nCopies(301, "S")))));
        assertEquals("15008", lessonCode(token, textbookId, lessonBody("Unit 1", "T", "C", List.of(" "))));
        assertEquals("15008", lessonCode(token, textbookId, lessonBody("Unit 1", "T", "C", List.of("s".repeat(501)))));
    }

    private JsonNode mergeAndSplitLesson(String token, long lessonId, JsonNode lesson) throws Exception {
        JsonNode sentences = lesson.path("sentences");
        ObjectNode update = objectMapper.createObjectNode();
        update.put("unitName", "Unit 1");
        update.put("title", "Hello");
        update.put("content", "updated content");
        ArrayNode updateSentences = update.putArray("sentences");
        addSentence(updateSentences, sentences.get(0).path("id").asLong(), "Hello, I am Tom. How are you?");
        addSentence(updateSentences, sentences.get(2).path("id").asLong(), "I am fine. Thank you.");
        addSentence(updateSentences, sentences.get(4).path("id").asLong(), "This is my");
        addSentence(updateSentences, null, "friend.");
        addSentence(updateSentences, sentences.get(5).path("id").asLong(), "Nice to meet you.");
        addSentence(updateSentences, sentences.get(6).path("id").asLong(), "Good morning.");
        addSentence(updateSentences, sentences.get(7).path("id").asLong(), "Goodbye.");
        return readData(putJson("/api/v1/admin/lessons/" + lessonId, token, update.toString()));
    }

    private JsonNode uploadAndAssertAudio(String token, long lessonId, byte[] wav) throws Exception {
        MockMultipartFile audio = new MockMultipartFile("audio", "demo.wav", "audio/wav", wav);
        JsonNode uploaded = readData(mockMvc.perform(multipart("/api/v1/admin/lessons/" + lessonId + "/audio")
                        .file(audio).header(AUTH, bearer(token)))
                .andExpect(jsonPath("$.data.audioReady").value(true))
                .andExpect(jsonPath("$.data.estimatedCount").value(0)));
        assertEquals(3, uploaded.path("sentences").size());
        for (JsonNode sentence : uploaded.path("sentences")) {
            assertFalse(sentence.path("startMs").isNull());
            assertFalse(sentence.path("endMs").isNull());
        }
        assertTrue(uploaded.path("audioDurationMs").asInt() > 0);
        return uploaded;
    }

    private void assertInvalidAudioRequests(String token, long lessonId, long silentLessonId) throws Exception {
        MockMultipartFile text = new MockMultipartFile("audio", "note.txt", "text/plain",
                "not audio".getBytes(StandardCharsets.UTF_8));
        expectCode(mockMvc.perform(multipart("/api/v1/admin/lessons/" + lessonId + "/audio")
                .file(text).header(AUTH, bearer(token))), "15009");
        MockMultipartFile empty = new MockMultipartFile("audio", "empty.wav", "audio/wav", new byte[0]);
        expectCode(mockMvc.perform(multipart("/api/v1/admin/lessons/" + lessonId + "/audio")
                .file(empty).header(AUTH, bearer(token))), "15009");
        expectCode(getWithToken("/api/v1/lessons/" + silentLessonId + "/audio", token), "15012");
    }

    private void assertRangeResponses(String token, long lessonId, byte[] wav) throws Exception {
        mockMvc.perform(get("/api/v1/lessons/" + lessonId + "/audio").header(AUTH, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, String.valueOf(wav.length)))
                .andExpect(content().bytes(wav));
        mockMvc.perform(get("/api/v1/lessons/" + lessonId + "/audio").header(AUTH, bearer(token))
                        .header(HttpHeaders.RANGE, "bytes=0-9"))
                .andExpect(status().is(206))
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 0-9/" + wav.length))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, "10"))
                .andExpect(content().bytes(Arrays.copyOf(wav, 10)));
        mockMvc.perform(get("/api/v1/lessons/" + lessonId + "/audio").header(AUTH, bearer(token))
                        .header(HttpHeaders.RANGE, "bytes=999999-"))
                .andExpect(status().is(416))
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes */" + wav.length));
    }

    private void assertInvalidTimings(String token, long lessonId, JsonNode uploaded, int durationMs) throws Exception {
        expectCode(putJson("/api/v1/admin/lessons/" + lessonId + "/audio/timings", token,
                putTimings(uploaded, durationMs, false)), "15011");
        expectCode(putJson("/api/v1/admin/lessons/" + lessonId + "/audio/timings", token,
                putTimings(uploaded, durationMs, true)), "15011");
        List<JsonNode> sentences = sentencesOf(uploaded);
        expectCode(putJson("/api/v1/admin/lessons/" + lessonId + "/audio/timings", token,
                timingsBody(List.of(
                        timing(sentences.get(0).path("id").asLong(), 0, 600),
                        timing(sentences.get(1).path("id").asLong(), 600, 1200),
                        timing(sentences.get(2).path("id").asLong(), 1200, durationMs + 1)))), "15011");
    }

    private JsonNode saveValidTimings(String token, long lessonId, JsonNode uploaded, int durationMs)
            throws Exception {
        List<JsonNode> sentences = sentencesOf(uploaded);
        String validTimings = timingsBody(List.of(
                timing(sentences.get(0).path("id").asLong(), 0, 600),
                timing(sentences.get(1).path("id").asLong(), 600, 1200),
                timing(sentences.get(2).path("id").asLong(), 1200, durationMs)));
        JsonNode saved = readData(putJson("/api/v1/admin/lessons/" + lessonId + "/audio/timings", token,
                validTimings));
        assertEquals(0, saved.path("sentences").get(0).path("startMs").asInt());
        assertEquals(600, saved.path("sentences").get(0).path("endMs").asInt());
        assertTrue(saved.path("audioReady").asBoolean());
        return saved;
    }

    private void assertTimingPreservedAfterLessonUpdate(String token, long lessonId, JsonNode saved,
                                                        int durationMs) throws Exception {
        List<JsonNode> sentences = sentencesOf(saved);
        ObjectNode update = objectMapper.createObjectNode();
        update.put("unitName", "Unit 1");
        update.put("title", "Audio");
        update.put("content", "Hello there. How are you? Fine. Another.");
        ArrayNode updateSentences = update.putArray("sentences");
        for (int i = 0; i < 3; i++) {
            addSentence(updateSentences, sentences.get(i).path("id").asLong(), sentences.get(i).path("text").asText());
        }
        addSentence(updateSentences, null, "Another sentence.");
        JsonNode updated = readData(putJson("/api/v1/admin/lessons/" + lessonId, token, update.toString()));
        assertEquals(4, updated.path("sentences").size());
        assertTrue(updated.path("audioReady").asBoolean());
        for (int i = 0; i < 3; i++) {
            assertEquals(sentences.get(i).path("startMs").asInt(),
                    updated.path("sentences").get(i).path("startMs").asInt());
            assertEquals(sentences.get(i).path("endMs").asInt(),
                    updated.path("sentences").get(i).path("endMs").asInt());
        }
        JsonNode estimated = updated.path("sentences").get(3);
        assertFalse(estimated.path("startMs").isNull());
        assertFalse(estimated.path("endMs").isNull());
        assertTrue(estimated.path("startMs").asInt() < estimated.path("endMs").asInt());
        assertTrue(estimated.path("endMs").asInt() <= durationMs);
    }

    private List<JsonNode> sentencesOf(JsonNode lesson) {
        List<JsonNode> sentences = new ArrayList<>();
        lesson.path("sentences").forEach(sentences::add);
        return sentences;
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

    private Login adminLogin(String phone) throws Exception {
        Login login = login(phone);
        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1 WHERE id = ?", login.userId());
        return login;
    }

    private long createTextbook(String token, int grade, int semester) throws Exception {
        String body = "{\"grade\":" + grade + ",\"semester\":" + semester + "}";
        return readData(postJson("/api/v1/admin/textbooks", token, body)).path("id").asLong();
    }

    private JsonNode createLesson(String token, long textbookId, String unitName, String title, String content,
                                  List<String> texts) throws Exception {
        String body = lessonBody(unitName, title, content, texts).toString();
        return readData(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token, body));
    }

    private ObjectNode lessonBody(String unitName, String title, String content, List<String> texts) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", unitName);
        body.put("title", title);
        body.put("content", content);
        ArrayNode sentences = body.putArray("sentences");
        for (String text : texts) {
            sentences.addObject().put("text", text);
        }
        return body;
    }

    private String lessonCode(String token, long textbookId, ObjectNode body) throws Exception {
        return readCode(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token, body.toString()));
    }

    private void addSentence(ArrayNode sentences, Long id, String text) {
        ObjectNode sentence = sentences.addObject();
        if (id != null) {
            sentence.put("id", id);
        }
        sentence.put("text", text);
    }

    private String timingsBody(List<ObjectNode> timings) {
        ObjectNode body = objectMapper.createObjectNode();
        ArrayNode array = body.putArray("timings");
        timings.forEach(array::add);
        return body.toString();
    }

    private ObjectNode timing(long sentenceId, int startMs, int endMs) {
        ObjectNode timing = objectMapper.createObjectNode();
        timing.put("sentenceId", sentenceId);
        timing.put("startMs", startMs);
        timing.put("endMs", endMs);
        return timing;
    }

    private String putTimings(JsonNode lesson, int durationMs, boolean duplicate) {
        List<JsonNode> sentences = new ArrayList<>();
        lesson.path("sentences").forEach(sentences::add);
        List<ObjectNode> timings = new ArrayList<>();
        if (duplicate) {
            timings.add(timing(sentences.get(0).path("id").asLong(), 0, 100));
            timings.add(timing(sentences.get(0).path("id").asLong(), 100, 200));
            timings.add(timing(sentences.get(1).path("id").asLong(), 200, durationMs));
            return timingsBody(timings);
        }
        for (int i = 0; i < sentences.size() - 1; i++) {
            timings.add(timing(sentences.get(i).path("id").asLong(), i * 100, (i + 1) * 100));
        }
        return timingsBody(timings);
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

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static byte[] wavWithPauses() throws IOException {
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        writeTone(pcm, 400);
        writeSilence(pcm, 400);
        writeTone(pcm, 400);
        writeSilence(pcm, 400);
        writeTone(pcm, 400);
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        int frameCount = pcm.size() / 2;
        ByteArrayOutputStream wav = new ByteArrayOutputStream();
        try (AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(pcm.toByteArray()), format, frameCount)) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, wav);
        }
        return wav.toByteArray();
    }

    private static void writeTone(ByteArrayOutputStream output, int durationMs) {
        int samples = durationMs * SAMPLE_RATE / 1000;
        for (int i = 0; i < samples; i++) {
            int sample = (int) Math.round(Math.sin(2 * Math.PI * 440 * i / SAMPLE_RATE) * TONE_AMPLITUDE);
            output.write(sample & 0xFF);
            output.write((sample >> 8) & 0xFF);
        }
    }

    private static void writeSilence(ByteArrayOutputStream output, int durationMs) {
        output.writeBytes(new byte[durationMs * SAMPLE_RATE / 1000 * 2]);
    }

    private record Login(long userId, String token) {
    }
}
