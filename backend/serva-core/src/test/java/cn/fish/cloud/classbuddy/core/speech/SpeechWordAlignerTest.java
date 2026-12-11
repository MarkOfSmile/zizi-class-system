package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;
import cn.fish.cloud.classbuddy.core.speech.support.SpeechWordAligner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 逐词对齐测试：参考词覆盖、漏读、多读忽略、未知按读错与顺序兜底。
 */
class SpeechWordAlignerTest {

    @Test
    void shouldAlignAllCorrectWords() {
        var aligned = SpeechWordAligner.align("I like apples.",
                List.of(word("I", "I", IssueType.NONE), word("like", "like", IssueType.NONE),
                        word("apples", "apples", IssueType.NONE)));

        assertEquals(3, aligned.words().size());
        assertEquals("I", aligned.words().get(0).getWord());
        assertEquals("CORRECT", aligned.words().get(0).getStatus());
        assertEquals(0, aligned.problemWords().size());
        assertEquals(0, aligned.problemCount());
    }

    @Test
    void shouldMarkMissingWordWhenProviderSkipsIt() {
        var aligned = SpeechWordAligner.align("I like red apples",
                List.of(word("I", "I", IssueType.NONE), word("like", "like", IssueType.NONE),
                        word("apples", "apples", IssueType.NONE)));

        assertEquals(4, aligned.words().size());
        assertEquals("MISSING", aligned.words().get(2).getStatus());
        assertEquals("MISSING", aligned.words().get(2).getStatus());
        assertEquals(1, aligned.problemWords().size());
        assertEquals("red", aligned.problemWords().get(0).getWord());
        assertEquals("MISSING", aligned.problemWords().get(0).getType());
    }

    @Test
    void shouldIgnoreExtraWords() {
        var aligned = SpeechWordAligner.align("I like apples",
                List.of(word("I", "I", IssueType.NONE), word("like", "like", IssueType.NONE),
                        word("very", null, IssueType.EXTRA), word("apples", "apples", IssueType.NONE)));

        assertEquals(3, aligned.words().size());
        assertTrue(aligned.words().stream().allMatch(item -> "CORRECT".equals(item.getStatus())));
        assertEquals(0, aligned.problemWords().size());
    }

    @Test
    void shouldTreatUnknownAsMisread() {
        var aligned = SpeechWordAligner.align("I like apples",
                List.of(word("I", "I", IssueType.NONE), word("like", "like", IssueType.UNKNOWN),
                        word("apples", "apples", IssueType.NONE)));

        assertEquals("MISREAD", aligned.words().get(1).getStatus());
        assertEquals("like", aligned.problemWords().get(0).getWord());
        assertEquals("MISREAD", aligned.problemWords().get(0).getType());
    }

    @Test
    void shouldFallbackToNextReferenceWordWhenWordMismatches() {
        var aligned = SpeechWordAligner.align("I like oranges",
                List.of(word("I", "I", IssueType.NONE), word("like", "like", IssueType.NONE),
                        word("apples", "apples", IssueType.NONE)));

        assertEquals(3, aligned.words().size());
        assertEquals("oranges", aligned.words().get(2).getWord());
        assertEquals("MISREAD", aligned.words().get(2).getStatus());
    }

    @Test
    void shouldMarkRemainingWordsMissingWhenProviderStopsEarly() {
        var aligned = SpeechWordAligner.align("I like red apples",
                List.of(word("I", "I", IssueType.NONE)));

        assertEquals(4, aligned.words().size());
        assertEquals("MISSING", aligned.words().get(1).getStatus());
        assertEquals("MISSING", aligned.words().get(3).getStatus());
        assertEquals(3, aligned.problemCount());
    }

    private static SpeechWord word(String word, String reference, IssueType issueType) {
        return new SpeechWord(word, reference, 88.0, null, issueType);
    }
}
