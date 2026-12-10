package cn.fish.cloud.classbuddy.boot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 朗读评测与记录应用级测试：mock 评测、临时文件清理、记录创建、聚合、分页、越权与校验错误码。
 *
 * <p>使用 H2 内存库（PostgreSQL 兼容模式）与 MockMvc；音频素材由测试内合成 16kHz/16bit/单声道 WAV，
 * 不依赖转码工具与真实评测厂商。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReadingRecordApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String ADMIN_PHONE = "13800138031";

    private static final String STUDENT_PHONE = "13800138032";

    private static final String OTHER_PHONE = "13800138033";

    private static final String REFERENCE_TEXT = "I love reading books";

    private static final String TEXTBOOK_NAME = "六年级上册";

    private static final String UNIT_NAME = "Unit 1";

    private static final String LESSON_TITLE = "Hello";

    private static final int SAMPLE_RATE = 16000;

    private static final double TONE_AMPLITUDE = 12000.0;

    private static final String TRANSCODE_TEMP_PREFIX = "audio-";

    private static final String UPLOAD_TEMP_PREFIX = "speech-upload-";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM cs_reading_record");
        jdbcTemplate.update("DELETE FROM cs_lesson_sentence");
        jdbcTemplate.update("DELETE FROM cs_lesson");
        jdbcTemplate.update("DELETE FROM cs_textbook");
    }

    @Test
    void shouldEvaluateSpeechWithMockProviderAndCleanTempFiles() throws Exception {
        Login admin = adminLogin(ADMIN_PHONE);
        Login student = login(STUDENT_PHONE);
        long lessonId = prepareLesson(admin.token());
        Set<String> transcodeBefore = listTempFiles(transcodeTempDir(), TRANSCODE_TEMP_PREFIX);
        Set<String> uploadBefore = listTempFiles(rootTempDir(), UPLOAD_TEMP_PREFIX);

        byte[] wav = wav(1000);
        multipartRequest(student.token(), lessonId, REFERENCE_TEXT, wav)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.score").value(88))
                .andExpect(jsonPath("$.data.errorWords.length()").value(1))
                .andExpect(jsonPath("$.data.errorWords[0].word").value("reading"))
                .andExpect(jsonPath("$.data.errorWords[0].type").value("MISREAD"));

        expectCode(multipartRequest(student.token(), lessonId, REFERENCE_TEXT, new byte[0]), "18001");
        expectCode(multipartRequest(student.token(), lessonId, REFERENCE_TEXT, wav(200)), "18003");
        expectCode(mockMvc.perform(multipart("/api/v1/speech/evaluations")
                .file(new MockMultipartFile("audio", "answer.wav", "audio/wav", wav))
                .param("sentenceSeq", "1")
                .param("referenceText", REFERENCE_TEXT)
                .header(AUTH, bearer(student.token()))), "18006");

        assertNoNewTempFiles(transcodeBefore, listTempFiles(transcodeTempDir(), TRANSCODE_TEMP_PREFIX));
        assertNoNewTempFiles(uploadBefore, listTempFiles(rootTempDir(), UPLOAD_TEMP_PREFIX));
    }

    @Test
    void shouldCreateRecordsAndAggregateByLesson() throws Exception {
        Login admin = adminLogin(ADMIN_PHONE);
        Login student = login(STUDENT_PHONE);
        long lessonId = prepareLesson(admin.token());

        JsonNode first = createRecord(student.token(), lessonId, 3, List.of(
                sentence(1, "Hello.", 90, List.of(word("hello", "MISREAD"))),
                sentence(2, "How are you?", 81, List.of())));
        assertEquals(86, first.path("totalScore").asInt());
        assertEquals(2, first.path("practicedCount").asInt());
        assertEquals(3, first.path("totalCount").asInt());
        assertFalse(first.path("completed").asBoolean());
        assertEquals(2, first.path("sentences").size());
        assertEquals("hello", first.path("sentences").get(0).path("errorWords").get(0).path("word").asText());
        assertEquals("MISREAD", first.path("sentences").get(0).path("errorWords").get(0).path("type").asText());

        JsonNode second = createRecord(student.token(), lessonId, 3, List.of(
                sentence(1, "Hello.", 77, List.of()),
                sentence(2, "How are you?", 78, List.of()),
                sentence(3, "I am fine.", 79, List.of())));
        assertEquals(78, second.path("totalScore").asInt());
        assertEquals(3, second.path("practicedCount").asInt());
        assertTrue(second.path("completed").asBoolean());

        JsonNode summary = readData(getWithToken("/api/v1/reading-records/summary", student.token()));
        assertEquals(1, summary.size());
        assertEquals(String.valueOf(lessonId), summary.get(0).path("lessonId").asText());
        assertEquals(TEXTBOOK_NAME, summary.get(0).path("textbookName").asText());
        assertEquals(UNIT_NAME, summary.get(0).path("unitName").asText());
        assertEquals(LESSON_TITLE, summary.get(0).path("lessonTitle").asText());
        assertEquals(78, summary.get(0).path("lastScore").asInt());
        assertEquals(2, summary.get(0).path("practiceCount").asInt());
        assertFalse(summary.get(0).path("lastPracticedAt").isNull());

        JsonNode firstPage = readPage(student.token(), lessonId, 1, 1);
        assertEquals(2, firstPage.path("pageParam").path("total").asInt());
        assertEquals(1, firstPage.path("data").size());
        assertEquals(second.path("id").asText(), firstPage.path("data").get(0).path("id").asText());

        JsonNode secondPage = readPage(student.token(), lessonId, 2, 1);
        assertEquals(first.path("id").asText(), secondPage.path("data").get(0).path("id").asText());

        JsonNode detail = readData(getWithToken("/api/v1/reading-records/" + first.path("id").asText(),
                student.token()));
        assertEquals(TEXTBOOK_NAME, detail.path("textbookName").asText());
        assertEquals(UNIT_NAME, detail.path("unitName").asText());
        assertEquals(LESSON_TITLE, detail.path("lessonTitle").asText());
        assertEquals(2, detail.path("sentences").size());
        assertEquals(90, detail.path("sentences").get(0).path("score").asInt());
        assertEquals("MISREAD", detail.path("sentences").get(0).path("errorWords").get(0).path("type").asText());
    }

    @Test
    void shouldValidateReadingRecordRequestsAndOwnership() throws Exception {
        Login admin = adminLogin(ADMIN_PHONE);
        Login student = login(STUDENT_PHONE);
        Login other = login(OTHER_PHONE);
        long lessonId = prepareLesson(admin.token());

        expectCode(postRecord(student.token(), recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, 0,
                List.of())), "15007");
        expectCode(postRecord(student.token(), recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, 3,
                List.of())), "15007");
        expectCode(postRecord(student.token(), recordBody(lessonId, "x".repeat(21), UNIT_NAME, LESSON_TITLE, 1,
                List.of(sentence(1, "Hello.", 90, List.of())))), "15007");
        expectCode(postRecord(student.token(), recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, 1,
                List.of(sentence(1, " ", 90, List.of())))), "15008");
        expectCode(postRecord(student.token(), recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, 1,
                List.of(sentence(1, "Hello.", 101, List.of())))), "15008");
        expectCode(postRecord(student.token(), recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, 1,
                List.of(sentence(1, "Hello.", 90, List.of(word("hello", "NONE")))))), "15008");
        expectCode(postRecord(student.token(), recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, 2,
                List.of(sentence(1, "Hello.", 90, List.of()), sentence(1, "Again.", 80, List.of())))), "15008");
        expectCode(postRecord(student.token(), recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, 2,
                List.of(sentence(3, "Hello.", 90, List.of())))), "15008");

        expectCode(getWithToken("/api/v1/reading-records?lessonId=" + lessonId + "&pageNum=0&pageSize=10",
                student.token()), "15013");
        expectCode(getWithToken("/api/v1/reading-records?lessonId=" + lessonId + "&pageNum=1&pageSize=101",
                student.token()), "15013");
        expectCode(getWithToken("/api/v1/reading-records?pageNum=1&pageSize=10", student.token()), "15013");

        JsonNode record = createRecord(student.token(), lessonId, 3,
                List.of(sentence(1, "Hello.", 90, List.of())));
        expectCode(getWithToken("/api/v1/reading-records/" + record.path("id").asText(), other.token()), "15014");
        expectCode(getWithToken("/api/v1/reading-records/999999999", student.token()), "15014");
    }

    private ResultActions multipartRequest(String token, long lessonId, String referenceText, byte[] audioBytes)
            throws Exception {
        MockMultipartFile audio = new MockMultipartFile("audio", "answer.wav", "audio/wav", audioBytes);
        return mockMvc.perform(multipart("/api/v1/speech/evaluations")
                .file(audio)
                .param("lessonId", String.valueOf(lessonId))
                .param("sentenceSeq", "1")
                .param("referenceText", referenceText)
                .header(AUTH, bearer(token)));
    }

    private long prepareLesson(String token) throws Exception {
        long textbookId = readData(postJson("/api/v1/admin/textbooks", token,
                "{\"grade\":6,\"semester\":1}")).path("id").asLong();
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", UNIT_NAME);
        body.put("title", LESSON_TITLE);
        body.put("content", REFERENCE_TEXT);
        body.putArray("sentences").addObject().put("text", REFERENCE_TEXT);
        return readData(postJson("/api/v1/admin/textbooks/" + textbookId + "/lessons", token,
                body.toString())).path("id").asLong();
    }

    private JsonNode createRecord(String token, long lessonId, int totalCount, List<ObjectNode> sentences)
            throws Exception {
        return readData(postRecord(token, recordBody(lessonId, TEXTBOOK_NAME, UNIT_NAME, LESSON_TITLE, totalCount,
                sentences)));
    }

    private ObjectNode recordBody(long lessonId, String textbookName, String unitName, String lessonTitle,
                                  int totalCount, List<ObjectNode> sentences) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("lessonId", lessonId);
        body.put("textbookName", textbookName);
        body.put("unitName", unitName);
        body.put("lessonTitle", lessonTitle);
        body.put("totalCount", totalCount);
        var array = body.putArray("sentences");
        sentences.forEach(array::add);
        return body;
    }

    private ObjectNode sentence(int seq, String text, int score, List<ObjectNode> errorWords) {
        ObjectNode sentence = objectMapper.createObjectNode();
        sentence.put("seq", seq);
        sentence.put("text", text);
        sentence.put("score", score);
        var array = sentence.putArray("errorWords");
        errorWords.forEach(array::add);
        return sentence;
    }

    private ObjectNode word(String word, String type) {
        ObjectNode issue = objectMapper.createObjectNode();
        issue.put("word", word);
        issue.put("type", type);
        return issue;
    }

    private ResultActions postRecord(String token, ObjectNode body) throws Exception {
        return postJson("/api/v1/reading-records", token, body.toString());
    }

    private ResultActions postJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(post(path).header(AUTH, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions getWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(AUTH, bearer(token)));
    }

    private JsonNode readPage(String token, long lessonId, long pageNum, long pageSize) throws Exception {
        String json = mockMvc.perform(get("/api/v1/reading-records").header(AUTH, bearer(token))
                        .param("lessonId", String.valueOf(lessonId))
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

    private Login adminLogin(String phone) throws Exception {
        Login login = login(phone);
        jdbcTemplate.update("UPDATE cs_user SET is_admin = 1 WHERE id = ?", login.userId());
        return login;
    }

    private Set<String> listTempFiles(Path dir, String prefix) {
        if (!Files.isDirectory(dir)) {
            return Set.of();
        }
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.startsWith(prefix))
                    .collect(Collectors.toSet());
        }
        catch (IOException e) {
            throw new IllegalStateException("读取临时目录失败: " + dir, e);
        }
    }

    private void assertNoNewTempFiles(Set<String> before, Set<String> after) {
        Set<String> created = new HashSet<>(after);
        created.removeAll(before);
        assertTrue(created.isEmpty(), "临时文件未清理: " + created);
    }

    private static Path rootTempDir() {
        return Paths.get(System.getProperty("java.io.tmpdir"));
    }

    private static Path transcodeTempDir() {
        return rootTempDir().resolve("class-system-audio");
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static byte[] wav(int durationMs) throws IOException {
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
