package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;
import cn.fish.cloud.classbuddy.core.speech.support.TencentResultMapper;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessResponse;
import com.tencentcloudapi.soe.v20180724.models.WordRsp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 腾讯 SOE 结果映射单元测试：Finished 状态、单词映射、总分取整与失败状态。
 */
class TencentResultMapperTest {

    @Test
    void shouldMapFinishedResponse() {
        WordRsp ok = word("leaves", "leaves", 91f, 0L);
        WordRsp noMatch = word("are", "are", -1f, 3L);
        WordRsp missing = word("Where", "Where", 50f, 2L);
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Finished");
        response.setPronAccuracy(80f);
        response.setPronFluency(0.9f);
        response.setPronCompletion(0.8f);
        response.setSuggestedScore(84.6f);
        response.setRequestId("req-1");
        response.setWords(new WordRsp[]{ok, noMatch, missing});

        SpeechEvalResult result = TencentResultMapper.toResult(response);

        assertTrue(result.success());
        assertFalse(result.rejected());
        assertEquals(85.0, result.score(), 1e-9, "SuggestedScore 应四舍五入");
        assertEquals(3, result.words().size());

        assertEquals("leaves", result.words().get(0).word());
        assertEquals("leaves", result.words().get(0).referenceWord());
        assertEquals(91.0, result.words().get(0).score(), 1e-9);
        assertEquals("0", result.words().get(0).matchTag());
        assertEquals(IssueType.NONE, result.words().get(0).issueType());

        assertNull(result.words().get(1).score(), "PronAccuracy<0 时单词分必须为空");
        assertEquals(IssueType.UNKNOWN, result.words().get(1).issueType());
        assertEquals("3", result.words().get(1).matchTag());

        assertEquals(IssueType.MISSING, result.words().get(2).issueType());
    }

    @Test
    void shouldFallbackToPronAccuracyWhenSuggestedScoreAbsent() {
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Finished");
        response.setPronAccuracy(72.4f);
        response.setWords(new WordRsp[]{word("hello", "hello", 72f, 0L)});

        SpeechEvalResult result = TencentResultMapper.toResult(response);

        assertTrue(result.success());
        assertEquals(72.0, result.score(), 1e-9);
    }

    @Test
    void shouldReturnNullScoreWhenAccuracyNegative() {
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Finished");
        response.setPronAccuracy(-1f);
        response.setWords(new WordRsp[]{word("hello", "hello", -1f, 0L)});

        SpeechEvalResult result = TencentResultMapper.toResult(response);

        assertTrue(result.success());
        assertNull(result.score());
    }

    @Test
    void shouldTreatFailedStatusAsFailure() {
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Failed");
        response.setRequestId("req-2");

        SpeechEvalResult result = TencentResultMapper.toResult(response);

        assertFalse(result.success());
        assertEquals("SOE_NOT_FINISHED", result.errorCode());
    }

    @Test
    void shouldTreatUnfinishedStatusAsFailure() {
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Evaluating");

        SpeechEvalResult result = TencentResultMapper.toResult(response);

        assertFalse(result.success());
        assertEquals("SOE_NOT_FINISHED", result.errorCode());
    }

    @Test
    void shouldTreatEmptyWordsAsFailure() {
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Finished");
        response.setWords(new WordRsp[0]);

        SpeechEvalResult result = TencentResultMapper.toResult(response);

        assertFalse(result.success());
        assertEquals("SOE_EMPTY_RESULT", result.errorCode());
    }

    @Test
    void shouldTreatNullResponseAsFailure() {
        SpeechEvalResult result = TencentResultMapper.toResult(null);

        assertFalse(result.success());
        assertEquals("SOE_EMPTY_RESPONSE", result.errorCode());
    }

    @Test
    void shouldMapMatchTagToIssueType() {
        assertEquals(IssueType.NONE, TencentResultMapper.issueFor(0L, 90f));
        assertEquals(IssueType.EXTRA, TencentResultMapper.issueFor(1L, 90f));
        assertEquals(IssueType.MISSING, TencentResultMapper.issueFor(2L, 90f));
        assertEquals(IssueType.MISREAD, TencentResultMapper.issueFor(3L, 90f));
        assertEquals(IssueType.UNKNOWN, TencentResultMapper.issueFor(4L, 90f));
        assertEquals(IssueType.UNKNOWN, TencentResultMapper.issueFor(0L, -1f));
    }

    private static WordRsp word(String text, String reference, float accuracy, Long matchTag) {
        WordRsp word = new WordRsp();
        word.setWord(text);
        word.setReferenceWord(reference);
        word.setPronAccuracy(accuracy);
        word.setMatchTag(matchTag);
        return word;
    }
}