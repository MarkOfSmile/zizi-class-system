package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalRequest;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;
import cn.fish.cloud.classbuddy.core.speech.impl.MockSpeechEvalProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mock 评测提供方单元测试：固定 88 分与最长词 MISREAD 规则。
 */
class MockSpeechEvalProviderTest {

    private final MockSpeechEvalProvider provider = new MockSpeechEvalProvider();

    @Test
    void shouldReturnFixedScoreAndMarkLongestWordMisread() {
        SpeechEvalResult result = provider.evaluate(new SpeechEvalRequest(
                "Hello wonderful world", null, null));

        assertTrue(result.success());
        assertFalse(result.rejected());
        assertEquals(MockSpeechEvalProvider.TOTAL_SCORE, result.score(), 1e-9);
        assertEquals(3, result.words().size());
        SpeechWord misread = result.words().get(1);
        assertEquals("wonderful", misread.word());
        assertEquals(MockSpeechEvalProvider.MISREAD_SCORE, misread.score(), 1e-9);
        assertEquals(IssueType.MISREAD, misread.issueType());
        assertEquals(MockSpeechEvalProvider.TOTAL_SCORE, result.words().get(0).score(), 1e-9);
        assertEquals(MockSpeechEvalProvider.TOTAL_SCORE, result.words().get(2).score(), 1e-9);
    }

    @Test
    void shouldNotMarkErrorWhenLessThanThreeWords() {
        SpeechEvalResult result = provider.evaluate(new SpeechEvalRequest(
                "Hello world", null, null));

        assertTrue(result.success());
        assertEquals(MockSpeechEvalProvider.TOTAL_SCORE, result.score(), 1e-9);
        assertEquals(2, result.words().size());
        assertTrue(result.words().stream().allMatch(word -> word.issueType() == IssueType.NONE));
    }

    @Test
    void shouldMarkFirstLongestWordWhenLengthTied() {
        SpeechEvalResult result = provider.evaluate(new SpeechEvalRequest(
                "cat dog fox", null, null));

        assertEquals(3, result.words().size());
        assertEquals("cat", result.words().get(0).word());
        assertEquals(IssueType.MISREAD, result.words().get(0).issueType());
        assertEquals(IssueType.NONE, result.words().get(1).issueType());
        assertEquals(IssueType.NONE, result.words().get(2).issueType());
    }

    @Test
    void shouldReturnFixedScoreForBlankReferenceText() {
        SpeechEvalResult result = provider.evaluate(new SpeechEvalRequest("", null, null));

        assertTrue(result.success());
        assertEquals(MockSpeechEvalProvider.TOTAL_SCORE, result.score(), 1e-9);
        assertTrue(result.words().isEmpty());
    }

    @Test
    void shouldReturnAllCorrectInHomeworkModeWhenShortAudio() {
        SpeechEvalResult result = provider.evaluate(new SpeechEvalRequest(
                "Hello wonderful world", null, null, SpeechPurpose.HOMEWORK, 2000L));

        assertTrue(result.success());
        assertTrue(result.words().stream().allMatch(word -> word.issueType() == IssueType.NONE));
    }

    @Test
    void shouldMarkLongestWordInHomeworkModeWhenLongAudio() {
        SpeechEvalResult result = provider.evaluate(new SpeechEvalRequest(
                "Hello wonderful world", null, null, SpeechPurpose.HOMEWORK, 3000L));

        assertTrue(result.words().stream().anyMatch(word -> word.issueType() == IssueType.MISREAD));
        assertEquals("wonderful", result.words().stream()
                .filter(word -> word.issueType() == IssueType.MISREAD)
                .findFirst()
                .orElseThrow()
                .word());
    }
}