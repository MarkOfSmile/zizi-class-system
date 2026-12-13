package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPhoneReportDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechSentenceReportDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordReportDTO;
import cn.fish.cloud.classbuddy.core.speech.support.SoeReportParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 整段评测完整报告解析测试：分数取值/换算、逐句、逐词、音素与异常结果。
 */
class SoeReportParserTest {

    private static final int WORD_PASS_SCORE = 60;

    private final SoeReportParser parser = new SoeReportParser(WORD_PASS_SCORE);

    @Test
    void shouldPreferSuggestedScoreAndConvertDimensions() {
        String raw = "{\"SuggestedScore\":85.5,\"PronAccuracy\":0.82,\"PronFluency\":0.9,"
                + "\"PronCompletion\":0.75,\"Words\":["
                + word("hello", "hello_1", 0.9, 0.8, 0) + "]}";

        SpeechReportDTO report = parser.parse("hello", raw);

        assertEquals(86, report.getScore());
        assertEquals(82, report.getAccuracy());
        assertEquals(90, report.getFluency());
        assertEquals(75, report.getCompletion());
        assertEquals(1, report.getWords().size());
        SpeechWordReportDTO word = report.getWords().get(0);
        assertEquals("hello", word.getWord());
        assertEquals("hello", word.getReferenceWord());
        assertEquals(90, word.getAccuracy());
        assertEquals(80, word.getFluency());
        assertEquals("0", word.getMatchTag());
        assertEquals("NONE", word.getIssue());
        assertTrue(report.getSentences().isEmpty());
    }

    @Test
    void shouldFallbackToWeightedDimensionsWhenSuggestedScoreMissing() {
        String raw = "{\"PronAccuracy\":0.8,\"PronFluency\":0.9,\"PronCompletion\":0.9,"
                + "\"Words\":[" + word("hello", "hello_1", 0.9, 0.8, 0) + "]}";

        SpeechReportDTO report = parser.parse("hello", raw);

        assertEquals(84, report.getScore());
        assertEquals(80, report.getAccuracy());
    }

    @Test
    void shouldTreatNegativeDimensionsAsUnknown() {
        String raw = "{\"SuggestedScore\":70,\"PronAccuracy\":-1,\"PronFluency\":-1,"
                + "\"PronCompletion\":-1,\"Words\":["
                + word("hello", "hello_1", -1, -1, 0) + "]}";

        SpeechReportDTO report = parser.parse("hello", raw);

        assertEquals(70, report.getScore());
        assertNull(report.getAccuracy());
        assertNull(report.getFluency());
        assertNull(report.getCompletion());
        assertNull(report.getWords().get(0).getAccuracy());
        assertNull(report.getWords().get(0).getFluency());
    }

    @Test
    void shouldConvertRatioSuggestedScoreToHundredScale() {
        String raw = "{\"SuggestedScore\":0.855,\"Words\":["
                + word("hello", "hello_1", 0.9, 0.8, 0) + "]}";

        assertEquals(86, parser.parse("hello", raw).getScore());
    }

    @Test
    void shouldParseSentenceInfoWithSentenceAndWordPhones() {
        String raw = "{\"SuggestedScore\":80,\"PronAccuracy\":0.8,"
                + "\"Sentences\":[{\"RefText\":\"I like apples\",\"SuggestedScore\":0.9,"
                + "\"PronAccuracy\":0.85,\"PronFluency\":0.7,\"PronCompletion\":0.95,"
                + "\"Words\":["
                + wordWithPhone("I", "I_1", 0.9, 0.8, 0, "aɪ", "aɪ", "ReferencePhone", 1)
                + ","
                + wordWithPhone("apples", "apples_3", 0.5, 0.4, 0, "æ", "æ", "RefPhone", 0)
                + "],"
                + "\"PhoneInfos\":[{\"Phone\":\"s\",\"RefPhone\":\"s\",\"PronAccuracy\":0.7,"
                + "\"Stress\":2}]}]}";

        SpeechReportDTO report = parser.parse("I like apples", raw);

        assertEquals(80, report.getScore());
        assertEquals(1, report.getSentences().size());
        SpeechSentenceReportDTO sentence = report.getSentences().get(0);
        assertEquals(1, sentence.getSeq());
        assertEquals("I like apples", sentence.getText());
        assertEquals(90, sentence.getScore());
        assertEquals(85, sentence.getAccuracy());
        assertEquals(70, sentence.getFluency());
        assertEquals(95, sentence.getCompletion());
        assertEquals(2, sentence.getWords().size());
        assertEquals("I", sentence.getWords().get(0).getReferenceWord());
        assertEquals("apples", sentence.getWords().get(1).getReferenceWord());
        assertEquals("MISREAD", sentence.getWords().get(1).getIssue());
        SpeechPhoneReportDTO wordPhone = sentence.getWords().get(0).getPhones().get(0);
        assertEquals("aɪ", wordPhone.getPhone());
        assertEquals("aɪ", wordPhone.getReferencePhone());
        assertEquals(90, wordPhone.getAccuracy());
        assertEquals(1, wordPhone.getStress());
        assertEquals("æ", sentence.getWords().get(1).getPhones().get(0).getReferencePhone());
        assertEquals(1, sentence.getPhones().size());
        assertEquals("s", sentence.getPhones().get(0).getReferencePhone());
        assertEquals(2, sentence.getPhones().get(0).getStress());
        assertTrue(report.getWords().isEmpty());
    }

    @Test
    void shouldAcceptWordRspAndSinglePhoneInfo() {
        String raw = "{\"SuggestedScore\":90,\"SentenceInfo\":[{\"Sentence\":\"Hello\","
                + "\"SuggestedScore\":0.88,\"WordRsp\":[{\"Word\":\"Hello\","
                + "\"ReferenceWord\":\"Hello_1\",\"PronAccuracy\":0.9,\"PronFluency\":0.8,"
                + "\"MatchTag\":0,\"PhoneInfo\":{\"Phone\":\"h\",\"ReferencePhone\":\"h\","
                + "\"PronAccuracy\":0.9,\"Stress\":0}}]}]}";

        SpeechReportDTO report = parser.parse("Hello", raw);

        assertEquals(1, report.getSentences().size());
        SpeechSentenceReportDTO sentence = report.getSentences().get(0);
        assertEquals("Hello", sentence.getText());
        assertEquals(88, sentence.getScore());
        assertEquals(1, sentence.getWords().size());
        assertEquals(1, sentence.getWords().get(0).getPhones().size());
        assertEquals("h", sentence.getWords().get(0).getPhones().get(0).getPhone());
    }

    @Test
    void shouldFallbackToTopLevelWordsWithoutSentences() {
        String raw = "{\"SuggestedScore\":90,\"Words\":["
                + word("hello", "hello_1", 0.9, 0.8, 0) + ","
                + word("world", "world_2", 0.8, 0.8, 0) + "]}";

        SpeechReportDTO report = parser.parse("hello world", raw);

        assertTrue(report.getSentences().isEmpty());
        assertEquals(2, report.getWords().size());
        assertEquals(List.of("hello", "world"),
                report.getWords().stream().map(SpeechWordReportDTO::getWord).toList());
    }

    @Test
    void shouldMapAllMatchTags() {
        String raw = "{\"SuggestedScore\":60,\"Words\":["
                + word("one", "one_1", 0.5, 0.8, 0) + ","
                + word("two", "two_2", 0.9, 0.8, 4) + ","
                + word("three", "three_3", -1, -1, 1) + ","
                + word("four", "four_4", -1, -1, 2) + ","
                + word("five", "five_5", 0.2, 0.8, 3) + ","
                + word("six", "six_6", 0.9, 0.8, null) + "]}";

        SpeechReportDTO report = parser.parse("one two three four five six", raw);

        assertEquals(List.of("MISREAD", "NONE", "EXTRA", "MISSING", "MISREAD", "UNKNOWN"),
                report.getWords().stream().map(SpeechWordReportDTO::getIssue).toList());
    }

    @Test
    void shouldRejectInvalidOrEmptyResults() {
        assertCode("18008", () -> parser.parse("hello", null));
        assertCode("18008", () -> parser.parse("hello", "  "));
        assertCode("18008", () -> parser.parse("hello", "not-json"));
        assertCode("18008", () -> parser.parse("hello", "null"));
        assertCode("18008", () -> parser.parse("hello", "{}"));
        assertCode("18008", () -> parser.parse("hello", "{\"PronAccuracy\":-1,\"Words\":["
                + word("hello", "hello_1", 0.9, 0.8, 0) + "]}"));
        assertCode("18003", () -> parser.parse("hello", "{\"SuggestedScore\":50}"));
        assertCode("18003", () -> parser.parse("hello", "{\"SuggestedScore\":50,\"Words\":[]}"));
        assertCode("18003", () -> parser.parse("hello", "{\"SuggestedScore\":50,\"Words\":["
                + word("*", "*", -1, -1, 1) + "]}"));
    }

    private static String word(String word, String referenceWord, double accuracy, double fluency,
                               Integer matchTag) {
        String tag = matchTag == null ? "" : ",\"MatchTag\":" + matchTag;
        return "{\"Word\":\"" + word + "\",\"ReferenceWord\":\"" + referenceWord + "\","
                + "\"PronAccuracy\":" + accuracy + ",\"PronFluency\":" + fluency + tag + "}";
    }

    private static String wordWithPhone(String word, String referenceWord, double accuracy, double fluency,
                                        Integer matchTag, String phone, String referencePhone,
                                        String referenceKey, int stress) {
        return "{\"Word\":\"" + word + "\",\"ReferenceWord\":\"" + referenceWord + "\","
                + "\"PronAccuracy\":" + accuracy + ",\"PronFluency\":" + fluency
                + ",\"MatchTag\":" + matchTag + ",\"PhoneInfos\":[{\"Phone\":\"" + phone + "\",\""
                + referenceKey + "\":\"" + referencePhone + "\",\"PronAccuracy\":0.9,\"Stress\":" + stress
                + "}]}";
    }

    private static void assertCode(String expectedCode, Executable executable) {
        BusinessException exception = assertThrows(BusinessException.class, executable);
        assertEquals(expectedCode, exception.getCode());
    }
}
