package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordStatusDTO;
import cn.fish.cloud.classbuddy.core.speech.support.SoeResultParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 新版评测结果解析测试：总分取值、比例换算、MatchTag 映射、序号后缀对齐与空结果拒绝。
 */
class SoeResultParserTest {

    private static final int WORD_PASS_SCORE = 60;

    private final SoeResultParser parser = new SoeResultParser(WORD_PASS_SCORE);

    @Test
    void shouldPreferSuggestedScoreAndRound() {
        String raw = "{\"SuggestedScore\":85.5,\"PronAccuracy\":0.82,\"Words\":["
                + word("hello", "hello_1", 0.9, 0) + "]}";

        SpeechEvaluationDTO result = parser.parse("hello", raw, SpeechPurpose.SENTENCE);

        assertEquals(86, result.getScore());
    }

    @Test
    void shouldFallbackToPronAccuracyWhenSuggestedScoreMissingOrNegative() {
        String missing = "{\"PronAccuracy\":0.82,\"Words\":[" + word("hello", "hello_1", 0.9, 0) + "]}";
        String negative = "{\"SuggestedScore\":-1,\"PronAccuracy\":0.9,\"Words\":["
                + word("hello", "hello_1", 0.9, 0) + "]}";

        assertEquals(82, parser.parse("hello", missing, SpeechPurpose.SENTENCE).getScore());
        assertEquals(90, parser.parse("hello", negative, SpeechPurpose.SENTENCE).getScore());
    }

    @Test
    void shouldKeepPerfectSuggestedScore() {
        String raw = "{\"SuggestedScore\":100,\"PronAccuracy\":1.0,\"PronFluency\":1.0,"
                + "\"PronCompletion\":1.0,\"Words\":[" + word("hello", "hello_1", 1.0, 0) + "]}";

        assertEquals(100, parser.parse("hello", raw, SpeechPurpose.SENTENCE).getScore());
    }

    @Test
    void shouldWeightTencentDimensionsWhenSuggestedScoreMissing() {
        String raw = "{\"PronAccuracy\":0.8,\"PronFluency\":0.9,\"PronCompletion\":0.9,"
                + "\"Words\":[" + word("hello", "hello_1", 0.9, 0) + "]}";

        assertEquals(84, parser.parse("hello", raw, SpeechPurpose.SENTENCE).getScore());
    }

    @Test
    void shouldConvertRatioScoreToHundredScale() {
        String raw = "{\"SuggestedScore\":0.855,\"Words\":[" + word("hello", "hello_1", 0.9, 0) + "]}";

        assertEquals(86, parser.parse("hello", raw, SpeechPurpose.SENTENCE).getScore());
    }

    @Test
    void shouldMapMatchTagsAndWordAccuracyThreshold() {
        String reference = "one two three four five six seven";
        String raw = "{\"SuggestedScore\":70,\"Words\":["
                + word("one", "one_1", 0.9, 0) + ","
                + word("two", "two_2", 0.5, 0) + ","
                + word("three", "three_3", 0.55, 4) + ","
                + word("four", "four_4", 0.9, 4) + ","
                + word("five", "five_5", -1, 2) + ","
                + word("six", "six_6", 20, 3) + ","
                + word("seven", "seven_7", 0.8, null) + "]}";

        SpeechEvaluationDTO result = parser.parse(reference, raw, SpeechPurpose.SENTENCE);

        assertEquals("CORRECT", statusOf(result, 0));
        assertEquals("MISREAD", statusOf(result, 1));
        assertEquals("MISREAD", statusOf(result, 2));
        assertEquals("CORRECT", statusOf(result, 3));
        assertEquals("MISSING", statusOf(result, 4));
        assertEquals("MISREAD", statusOf(result, 5));
        assertEquals("MISREAD", statusOf(result, 6));
        assertEquals(List.of("two", "three", "five", "six", "seven"),
                result.getErrorWords().stream().map(item -> item.getWord()).toList());
        assertEquals(List.of("MISREAD", "MISREAD", "MISSING", "MISREAD", "MISREAD"),
                result.getErrorWords().stream().map(item -> item.getType()).toList());
    }

    @Test
    void shouldTreatUnknownAccuracyAsPassForMatchedWord() {
        String raw = "{\"SuggestedScore\":90,\"Words\":[" + word("hello", "hello_1", -1, 0) + "]}";

        SpeechEvaluationDTO result = parser.parse("hello", raw, SpeechPurpose.SENTENCE);

        assertEquals("CORRECT", statusOf(result, 0));
        assertTrue(result.getErrorWords().isEmpty());
    }

    @Test
    void shouldStripReferenceWordSuffixBeforeAligning() {
        String reference = "I like apples";
        String raw = "{\"SuggestedScore\":90,\"Words\":["
                + word("I", "I_1", 0.9, 0) + ","
                + word("like", "like_2", 0.9, 0) + ","
                + word("apples", "apples_3", 0.9, 0) + "]}";

        SpeechEvaluationDTO result = parser.parse(reference, raw, SpeechPurpose.SENTENCE);

        assertEquals(3, result.getWords().size());
        assertTrue(result.getWords().stream().allMatch(item -> "CORRECT".equals(item.getStatus())));
        assertTrue(result.getErrorWords().isEmpty());
    }

    @Test
    void shouldCountExtraWordsWithoutAddingThemToProblems() {
        String reference = "hello world";
        String raw = "{\"SuggestedScore\":90,\"Words\":["
                + word("hello", "hello_1", 0.9, 0) + ","
                + word("*", "*", -1, 1) + ","
                + word("*", "*", -1, 1) + ","
                + word("world", "world_2", 0.9, 0) + "]}";

        SpeechEvaluationDTO result = parser.parse(reference, raw, SpeechPurpose.HOMEWORK);

        assertEquals(2, result.getExtraCount());
        assertEquals(2, result.getWords().size());
        assertTrue(result.getErrorWords().isEmpty());
    }

    @Test
    void shouldRejectEmptyOrAllExtraWords() {
        assertCode("18003", () -> parser.parse("hello", "{\"SuggestedScore\":0,\"Words\":[]}",
                SpeechPurpose.SENTENCE));
        assertCode("18003", () -> parser.parse("hello", "{\"SuggestedScore\":0}",
                SpeechPurpose.SENTENCE));
        assertCode("18003", () -> parser.parse("hello",
                "{\"SuggestedScore\":0,\"Words\":[" + word("*", "*", -1, 1) + "]}",
                SpeechPurpose.SENTENCE));
    }

    @Test
    void shouldRejectInvalidRawResult() {
        assertCode("18008", () -> parser.parse("hello", null, SpeechPurpose.SENTENCE));
        assertCode("18008", () -> parser.parse("hello", "  ", SpeechPurpose.SENTENCE));
        assertCode("18008", () -> parser.parse("hello", "not-json", SpeechPurpose.SENTENCE));
        assertCode("18008", () -> parser.parse("hello", "null", SpeechPurpose.SENTENCE));
        assertCode("18008", () -> parser.parse("hello",
                "{\"Words\":[" + word("hello", "hello_1", 0.9, 0) + "]}", SpeechPurpose.SENTENCE));
    }

    private static String statusOf(SpeechEvaluationDTO result, int index) {
        List<SpeechWordStatusDTO> words = result.getWords();
        return words.get(index).getStatus();
    }

    private static String word(String word, String referenceWord, double accuracy, Integer matchTag) {
        String tag = matchTag == null ? "" : ",\"MatchTag\":" + matchTag;
        return "{\"Word\":\"" + word + "\",\"ReferenceWord\":\"" + referenceWord + "\","
                + "\"PronAccuracy\":" + accuracy + ",\"PronFluency\":0.9" + tag + "}";
    }

    private static void assertCode(String expectedCode, Executable executable) {
        BusinessException exception = assertThrows(BusinessException.class, executable);
        assertEquals(expectedCode, exception.getCode());
    }
}
