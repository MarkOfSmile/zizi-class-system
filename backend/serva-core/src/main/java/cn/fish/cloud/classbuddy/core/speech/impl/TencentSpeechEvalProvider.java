package cn.fish.cloud.classbuddy.core.speech.impl;

import cn.fish.cloud.classbuddy.core.audio.support.WavPcmSupport;
import cn.fish.cloud.classbuddy.core.speech.SpeechEvalProvider;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalRequest;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;
import cn.fish.cloud.classbuddy.core.speech.support.TencentResultMapper;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.soe.v20180724.SoeClient;
import com.tencentcloudapi.soe.v20180724.models.InitOralProcessRequest;
import com.tencentcloudapi.soe.v20180724.models.InitOralProcessResponse;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessRequest;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessResponse;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

/**
 * 腾讯云智聆口语评测（SOE）提供方。
 *
 * <p>流程：InitOralProcess 初始化 → TransmitOralProcess 分片传输（16000 字节/片，末帧 IsEnd=1）
 * → 解析末帧 Finished 结果。音频要求 16kHz/16bit/单声道 PCM WAV，句子模式 ≤60 秒；
 * 每次调用构造 Credential/SoeClient，连接与读取超时由 ClientProfile 控制，异常统一返回失败。</p>
 */
public class TencentSpeechEvalProvider implements SpeechEvalProvider {

    /** 单次传输分片大小：16000 字节（约 500ms 的 16k/16bit/mono PCM） */
    private static final int CHUNK_SIZE = 16000;

    /** 分片上限 */
    private static final int MAX_CHUNKS = 3000;

    /** 句子模式最长秒数 */
    private static final int MAX_SECONDS_SENTENCE = 60;

    /** 连接超时（秒） */
    private static final int CONNECT_TIMEOUT_SECONDS = 10;

    /** 读取超时（秒） */
    private static final int READ_TIMEOUT_SECONDS = 20;

    /** 默认地域 */
    private static final String DEFAULT_REGION = "ap-guangzhou";

    /** 评分系数下限 */
    private static final double MIN_SCORE_COEFF = 1.0;

    /** 评分系数上限 */
    private static final double MAX_SCORE_COEFF = 4.0;

    private final String secretId;

    private final String secretKey;

    private final String region;

    private final double defaultScoreCoeff;

    public TencentSpeechEvalProvider(String secretId, String secretKey, String region, double defaultScoreCoeff) {
        this.secretId = secretId;
        this.secretKey = secretKey;
        this.region = region == null || region.isBlank() ? DEFAULT_REGION : region;
        this.defaultScoreCoeff = defaultScoreCoeff;
    }

    @Override
    public String name() {
        return "tencent";
    }

    @Override
    public SpeechEvalResult evaluate(SpeechEvalRequest request) {
        if (request == null || request.referenceText() == null || request.referenceText().isBlank()
                || request.audioPath() == null) {
            return SpeechEvalResult.failure("SOE_PARAM_INVALID", "评测参数不完整");
        }
        try {
            return doEvaluate(request);
        }
        catch (Exception e) {
            return SpeechEvalResult.failure("SOE_EXCEPTION",
                    e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private SpeechEvalResult doEvaluate(SpeechEvalRequest request) throws Exception {
        Path audioPath = request.audioPath();
        byte[] pcm = WavPcmSupport.readPcm(audioPath);
        if (pcm.length == 0) {
            return SpeechEvalResult.failure("SOE_EMPTY_AUDIO", "音频为空: " + audioPath);
        }
        if (pcm.length > (long) MAX_SECONDS_SENTENCE * WavPcmSupport.BYTES_PER_SECOND) {
            return SpeechEvalResult.failure("SOE_AUDIO_TOO_LONG",
                    "音频超过 " + MAX_SECONDS_SENTENCE + " 秒，请按句切分后再评测");
        }
        double scoreCoeff = request.scoreCoeff() == null ? defaultScoreCoeff : request.scoreCoeff();
        if (scoreCoeff < MIN_SCORE_COEFF || scoreCoeff > MAX_SCORE_COEFF) {
            return SpeechEvalResult.failure("SOE_SCORE_COEFF_INVALID",
                    "scoreCoeff 必须在 1.0~4.0 之间，当前: " + scoreCoeff);
        }
        int chunkCount = (pcm.length + CHUNK_SIZE - 1) / CHUNK_SIZE;
        if (chunkCount > MAX_CHUNKS) {
            return SpeechEvalResult.failure("SOE_TOO_MANY_CHUNKS", "音频分片数超过上限 " + MAX_CHUNKS);
        }

        SoeClient client = createClient();
        String sessionId = initSession(client, request.referenceText(), (float) scoreCoeff);
        TransmitOutcome outcome = transmit(client, sessionId, pcm, chunkCount);
        if (outcome.failureCode() != null) {
            return SpeechEvalResult.failure(outcome.failureCode(), outcome.failureMessage());
        }
        if (outcome.lastResponse() == null) {
            return SpeechEvalResult.failure("SOE_EMPTY_RESPONSE", "末帧没有返回结果");
        }
        return TencentResultMapper.toResult(outcome.lastResponse());
    }

    private SoeClient createClient() {
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setConnTimeout(CONNECT_TIMEOUT_SECONDS);
        httpProfile.setReadTimeout(READ_TIMEOUT_SECONDS);
        httpProfile.setWriteTimeout(READ_TIMEOUT_SECONDS);
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);
        return new SoeClient(new Credential(secretId, secretKey), region, clientProfile);
    }

    private String initSession(SoeClient client, String referenceText, float scoreCoeff) throws Exception {
        InitOralProcessRequest init = new InitOralProcessRequest();
        init.setSessionId(UUID.randomUUID().toString());
        init.setRefText(referenceText);
        init.setWorkMode(0L);
        init.setEvalMode(1L);
        init.setScoreCoeff(scoreCoeff);
        InitOralProcessResponse response = client.InitOralProcess(init);
        if (response == null || response.getSessionId() == null || response.getSessionId().isBlank()) {
            throw new IllegalStateException("InitOralProcess 未返回 SessionId");
        }
        return response.getSessionId();
    }

    /**
     * 分片传输；Status=Failed 视为失败。
     */
    private TransmitOutcome transmit(SoeClient client, String sessionId,
                                     byte[] pcm, int chunkCount) throws Exception {
        TransmitOralProcessResponse lastResponse = null;
        for (int i = 0; i < chunkCount; i++) {
            int from = i * CHUNK_SIZE;
            int to = Math.min(pcm.length, from + CHUNK_SIZE);
            boolean last = i == chunkCount - 1;
            TransmitOralProcessRequest transmit = new TransmitOralProcessRequest();
            transmit.setSessionId(sessionId);
            transmit.setSeqId((long) i + 1);
            transmit.setIsEnd(last ? 1L : 0L);
            transmit.setVoiceFileType(1L);
            transmit.setVoiceEncodeType(1L);
            transmit.setUserVoiceData(Base64.getEncoder().encodeToString(Arrays.copyOfRange(pcm, from, to)));
            TransmitOralProcessResponse response = client.TransmitOralProcess(transmit);
            if (response != null && "Failed".equalsIgnoreCase(response.getStatus())) {
                return TransmitOutcome.failure("SOE_FAILED",
                        "腾讯评测失败，requestId=" + response.getRequestId());
            }
            if (last) {
                lastResponse = response;
            }
        }
        return TransmitOutcome.success(lastResponse);
    }

    /**
     * 分片传输结果：失败时携带错误码，成功时携带末帧响应。
     */
    private record TransmitOutcome(TransmitOralProcessResponse lastResponse,
                                   String failureCode, String failureMessage) {

        static TransmitOutcome success(TransmitOralProcessResponse response) {
            return new TransmitOutcome(response, null, null);
        }

        static TransmitOutcome failure(String code, String message) {
            return new TransmitOutcome(null, code, message);
        }
    }
}