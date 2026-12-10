package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.IssueType;
import com.tencentcloudapi.soe.v20180724.models.PhoneInfo;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessResponse;
import com.tencentcloudapi.soe.v20180724.models.WordRsp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TencentResultMapperTest {

    @Test
    void mapsScoresWordsPhonesAndTags() {
        PhoneInfo phone = new PhoneInfo();
        phone.setPhone("l");
        phone.setReferencePhone("l");
        phone.setPronAccuracy(91f);
        phone.setMatchTag(0L);

        WordRsp ok = new WordRsp();
        ok.setWord("leaves");
        ok.setReferenceWord("leaves");
        ok.setPronAccuracy(91f);
        ok.setMatchTag(0L);
        ok.setMemBeginTime(0L);
        ok.setMemEndTime(500L);
        ok.setPhoneInfos(new PhoneInfo[]{phone});

        WordRsp noMatch = new WordRsp();
        noMatch.setWord("are");
        noMatch.setReferenceWord("are");
        noMatch.setPronAccuracy(-1f);
        noMatch.setMatchTag(3L);

        WordRsp missing = new WordRsp();
        missing.setWord("Where");
        missing.setReferenceWord("Where");
        missing.setPronAccuracy(50f);
        missing.setMatchTag(2L);

        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Finished");
        response.setPronAccuracy(80f);
        response.setPronFluency(0.9f);
        response.setPronCompletion(0.8f);
        response.setSuggestedScore(85f);
        response.setRequestId("req-1");
        response.setWords(new WordRsp[]{ok, noMatch, missing});

        EvalResult result = TencentResultMapper.toResult("tencent", "c1", response, 123);

        assertTrue(result.success());
        assertFalse(result.rejected());
        assertEquals(85.0, result.totalScore(), 1e-9);
        assertEquals(80.0, result.accuracyScore(), 1e-9);
        // 腾讯 SDK 用 Float 返回 0~1，乘 100 后会有 float 精度误差
        assertEquals(90.0, result.fluencyScore(), 1e-4);
        assertEquals(80.0, result.integrityScore(), 1e-4);
        assertEquals(3, result.words().size());

        assertEquals("leaves", result.words().get(0).word());
        assertEquals(91.0, result.words().get(0).score(), 1e-9);
        assertEquals(IssueType.NONE, result.words().get(0).issueType());
        assertEquals(0, result.words().get(0).startMs());
        assertEquals(500, result.words().get(0).endMs());
        assertEquals(1, result.words().get(0).phones().size());
        assertEquals(91.0, result.words().get(0).phones().get(0).score(), 1e-9);

        assertNull(result.words().get(1).score());
        assertEquals(IssueType.UNKNOWN, result.words().get(1).issueType());
        assertEquals(IssueType.MISSING, result.words().get(2).issueType());
    }

    @Test
    void unfinishedIsFailure() {
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Evaluating");
        EvalResult result = TencentResultMapper.toResult("tencent", "c1", response, 1);
        assertFalse(result.success());
        assertEquals("SOE_NOT_FINISHED", result.errorCode());
    }

    @Test
    void emptyWordsIsFailure() {
        TransmitOralProcessResponse response = new TransmitOralProcessResponse();
        response.setStatus("Finished");
        response.setWords(new WordRsp[0]);
        EvalResult result = TencentResultMapper.toResult("tencent", "c1", response, 1);
        assertFalse(result.success());
        assertEquals("SOE_EMPTY_RESULT", result.errorCode());
    }

    @Test
    void matchTagMapping() {
        assertEquals(IssueType.NONE, TencentResultMapper.issueFor(0L, 90f));
        assertEquals(IssueType.EXTRA, TencentResultMapper.issueFor(1L, 90f));
        assertEquals(IssueType.MISSING, TencentResultMapper.issueFor(2L, 90f));
        assertEquals(IssueType.MISREAD, TencentResultMapper.issueFor(3L, 90f));
        assertEquals(IssueType.UNKNOWN, TencentResultMapper.issueFor(4L, 90f));
        assertEquals(IssueType.UNKNOWN, TencentResultMapper.issueFor(0L, -1f));
    }
}
