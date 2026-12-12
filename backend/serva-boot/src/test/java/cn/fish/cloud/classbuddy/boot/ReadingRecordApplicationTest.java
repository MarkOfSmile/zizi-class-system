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
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 朗读评测与记录应用级测试：结果解析、记录创建、聚合、分页、越权与校验错误码。
 *
 * <p>评测走 mock 凭证模式；评测结果由测试构造腾讯云新版 SDK 同结构 JSON，经服务器解析后再建记录，
 * 不依赖录音上传、转码工具与真实评测厂商。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReadingRecordApplicationTest {

    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    private static final String ADMIN_PHONE = "13800138031";

    private static final String STUDENT_PHONE = "13800138032";

    private static final String OTHER_PHONE = "13800138033";

    private static final String FIRST_TEXT = "I love reading books";

    private static final String SECOND_TEXT = "How are you?";

    private static final String THIRD_TEXT = "I am fine.";

    private static final String TEXTBOOK_NAME = "六年级上册";

    private static final String UNIT_NAME = "Unit 1";

    private static final String LESSON_TITLE = "Hello";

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
    void shouldParseReportedResultsAndCreateRecords() throws Exception {
        Login admin = adminLogin(ADMIN_PHONE);
        Login student = login(STUDENT_PHONE);
        long lessonId = prepareLesson(admin.token());

        JsonNode flawed = parseResult(student.token(), FIRST_TEXT,
                resultJson(FIRST_TEXT, 88, "reading"));
        assertEquals(88, flawed.path("score").asInt());
        assertEquals(1, flawed.path("errorWords").size());
        assertEquals("reading", flawed.path("errorWords").get(0).path("word").asText());
        assertEquals("MISREAD", flawed.path("errorWords").get(0).path("type").asText());
        assertEquals(0, flawed.path("extraCount").asInt());

        JsonNode perfect = parseResult(student.token(), SECOND_TEXT,
                resultJson(SECOND_TEXT, 81, null));
        assertEquals(81, perfect.path("score").asInt());
        assertEquals(0, perfect.path("errorWords").size());

        JsonNode first = createRecord(student.token(), lessonId, 3,
                List.of(recordSentence(1, FIRST_TEXT, flawed), recordSentence(2, SECOND_TEXT, perfect)));
        assertEquals(85, first.path("totalScore").asInt());
        assertEquals(2, first.path("practicedCount").asInt());
        assertEquals(3, first.path("totalCount").asInt());
        assertFalse(first.path("completed").asBoolean());
        assertEquals("MISREAD", first.path("sentences").get(0).path("errorWords").get(0).path("type").asText());

        JsonNode second = createRecord(student.token(), lessonId, 3, List.of(
                recordSentence(1, FIRST_TEXT, parseResult(student.token(), FIRST_TEXT,
                        resultJson(FIRST_TEXT, 77, null))),
                recordSentence(2, SECOND_TEXT, parseResult(student.token(), SECOND_TEXT,
                        resultJson(SECOND_TEXT, 78, null))),
                recordSentence(3, THIRD_TEXT, parseResult(student.token(), THIRD_TEXT,
                        resultJson(THIRD_TEXT, 79, null)))));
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

        JsonNode firstPage = readPage(student.token(), lessonId, 1, 1);
        assertEquals(2, firstPage.path("pageParam").path("total").asInt());
        assertEquals(second.path("id").asText(), firstPage.path("data").get(0).path("id").asText());
        JsonNode secondPage = readPage(student.token(), lessonId, 2, 1);
        assertEquals(first.path("id").asText(), secondPage.path("data").get(0).path("id").asText());

        JsonNode detail = readData(getWithToken("/api/v1/reading-records/" + first.path("id").asText(),
                student.token()));
        assertEquals(TEXTBOOK_NAME, detail.path("textbookName").asText());
        assertEquals(2, detail.path("sentences").size());
        assertEquals(88, detail.path("sentences").get(0).path("score").asInt());
        assertEquals("MISREAD", detail.path("sentences").get(0).path("errorWords").get(0).path("type").asText());
    }

    @Test
    void shouldValidateReportedSpeechResults() throws Exception {
        Login student = login(STUDENT_PHONE);
        String token = student.token();

        expectCode(postJson("/api/v1/speech/results", token,
                resultRequest(" ", resultJson(FIRST_TEXT, 88, null))), "18006");
        expectCode(postJson("/api/v1/speech/results", token,
                resultRequest("x".repeat(501), resultJson(FIRST_TEXT, 88, null))), "18006");
        expectCode(postJson("/api/v1/speech/results", token,
                objectMapper.createObjectNode().put("referenceText", FIRST_TEXT).toString()), "18008");

        ObjectNode emptyWords = resultJson(FIRST_TEXT, 88, null);
        emptyWords.putArray("Words");
        expectCode(postJson("/api/v1/speech/results", token, resultRequest(FIRST_TEXT, emptyWords)), "18003");

        ObjectNode onlyExtra = objectMapper.createObjectNode();
        onlyExtra.put("SuggestedScore", 50);
        onlyExtra.putArray("Words").addObject().put("Word", "*").put("ReferenceWord", "*")
                .put("PronAccuracy", 90).put("MatchTag", 1);
        expectCode(postJson("/api/v1/speech/results", token, resultRequest(FIRST_TEXT, onlyExtra)), "18003");

        // SuggestedScore 为负时回退到 PronAccuracy；多读只计数，不进入问题词
        ObjectNode fallback = resultJson(FIRST_TEXT, 73, null);
        fallback.put("SuggestedScore", -1);
        fallback.withArray("Words").addObject().put("Word", "*").put("ReferenceWord", "*")
                .put("PronAccuracy", 90).put("MatchTag", 1);
        JsonNode parsed = parseResult(token, FIRST_TEXT, fallback);
        assertEquals(73, parsed.path("score").asInt());
        assertEquals(1, parsed.path("extraCount").asInt());
        assertEquals(0, parsed.path("errorWords").size());

        // 漏读词按 ReferenceWord 去 _序号 后缀后对齐
        ObjectNode missing = objectMapper.createObjectNode();
        missing.put("SuggestedScore", 66);
        ArrayNode words = missing.putArray("Words");
        words.addObject().put("Word", "I").put("ReferenceWord", "I_1").put("PronAccuracy", 90).put("MatchTag", 0);
        words.addObject().put("Word", "love").put("ReferenceWord", "love_2").put("PronAccuracy", 90).put("MatchTag", 0);
        words.addObject().put("Word", "reading").put("ReferenceWord", "reading_3").put("PronAccuracy", 90)
                .put("MatchTag", 0);
        words.addObject().put("Word", "books").put("ReferenceWord", "books_4").put("PronAccuracy", 0)
                .put("MatchTag", 2);
        JsonNode missingParsed = parseResult(token, FIRST_TEXT, missing);
        assertEquals(1, missingParsed.path("errorWords").size());
        assertEquals("books", missingParsed.path("errorWords").get(0).path("word").asText());
        assertEquals("MISSING", missingParsed.path("errorWords").get(0).path("type").asText());
    }

    @Test
    void shouldReturnMockSpeechCredential() throws Exception {
        Login student = login(STUDENT_PHONE);

        mockMvc.perform(post("/api/v1/speech/credentials").header(AUTH, bearer(student.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.mode").value("mock"))
                .andExpect(jsonPath("$.data.engineType").value("16k_en"))
                .andExpect(jsonPath("$.data.evalMode").value(1));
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

    private String resultRequest(String referenceText, ObjectNode result) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("referenceText", referenceText);
        body.set("result", result);
        return body.toString();
    }

    private JsonNode parseResult(String token, String referenceText, ObjectNode result) throws Exception {
        return readData(postJson("/api/v1/speech/results", token, resultRequest(referenceText, result)));
    }

    private ObjectNode recordSentence(int seq, String text, JsonNode parsed) {
        ObjectNode sentence = objectMapper.createObjectNode();
        sentence.put("seq", seq);
        sentence.put("text", text);
        sentence.put("score", parsed.path("score").asInt());
        ArrayNode errorWords = sentence.putArray("errorWords");
        for (JsonNode errorWord : parsed.path("errorWords")) {
            errorWords.addObject()
                    .put("word", errorWord.path("word").asText())
                    .put("type", errorWord.path("type").asText());
        }
        return sentence;
    }

    private static String normalize(String word) {
        return word == null ? "" : word.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9']", "");
    }

    private long prepareLesson(String token) throws Exception {
        long textbookId = readData(postJson("/api/v1/admin/textbooks", token,
                "{\"grade\":6,\"semester\":1}")).path("id").asLong();
        List<String> texts = List.of(FIRST_TEXT, SECOND_TEXT, THIRD_TEXT);
        ObjectNode body = objectMapper.createObjectNode();
        body.put("unitName", UNIT_NAME);
        body.put("title", LESSON_TITLE);
        body.put("content", String.join(" ", texts));
        ArrayNode sentences = body.putArray("sentences");
        texts.forEach(text -> sentences.addObject().put("text", text));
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
        ArrayNode array = body.putArray("sentences");
        sentences.forEach(array::add);
        return body;
    }

    private ObjectNode sentence(int seq, String text, int score, List<ObjectNode> errorWords) {
        ObjectNode sentence = objectMapper.createObjectNode();
        sentence.put("seq", seq);
        sentence.put("text", text);
        sentence.put("score", score);
        ArrayNode array = sentence.putArray("errorWords");
        errorWords.forEach(array::add);
        return sentence;
    }

    private ObjectNode word(String word, String type) {
        return objectMapper.createObjectNode().put("word", word).put("type", type);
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
                        .content("{\"phone\":\"" + phone + "\",\"password\":\"111111\"}"))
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

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private record Login(long userId, String token) {
    }
}
