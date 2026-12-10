package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.audio.AudioNormalizer;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalMode;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalRequest;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.soe.v20180724.SoeClient;
import com.tencentcloudapi.soe.v20180724.models.InitOralProcessRequest;
import com.tencentcloudapi.soe.v20180724.models.InitOralProcessResponse;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessRequest;
import com.tencentcloudapi.soe.v20180724.models.TransmitOralProcessResponse;

import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

/**
 * 腾讯云智聆口语评测（SOE）适配器。
 *
 * <p>流程：InitOralProcess 初始化 -> TransmitOralProcess 分片传输 -> 末帧 IsEnd=1
 * 返回 Finished 结果。音频要求 16kHz/16bit/单声道 PCM；单词/句子模式 ≤60 秒，
 * 段落模式 ≤300 秒。</p>
 */
public class TencentProvider implements SpeechEvalProvider {

    /** 约 500ms 的 16k/16bit/mono PCM。 */
    static final int CHUNK_SIZE = 16000;
    static final int MAX_CHUNKS = 3000;
    static final int BYTES_PER_SECOND = 16000 * 2;
    static final int MAX_SECONDS_WORD_OR_SENTENCE = 60;
    static final int MAX_SECONDS_PARAGRAPH = 300;

    private final String secretId;
    private final String secretKey;
    private final String region;
    private final AudioNormalizer audioNormalizer = new AudioNormalizer();

    public TencentProvider(String secretId, String secretKey, String region) {
        this.secretId = secretId;
        this.secretKey = secretKey;
        this.region = region == null || region.isBlank() ? "ap-guangzhou" : region;
    }

    @Override
    public String name() {
        return "tencent";
    }

    @Override
    public boolean requiresAudio() {
        return true;
    }

    @Override
    public EvalResult evaluate(EvalRequest request) {
        long start = System.nanoTime();
        try {
            return doEvaluate(request, start);
        } catch (Exception e) {
            return EvalResult.failure(name(), request.clipId(), "SOE_EXCEPTION",
                    e.getClass().getSimpleName() + ": " + e.getMessage(), elapsed(start));
        }
    }

    private EvalResult doEvaluate(EvalRequest request, long start) throws Exception {
        byte[] pcm = audioNormalizer.readPcm(request.audioPath());
        if (pcm.length == 0) {
            return EvalResult.failure(name(), request.clipId(), "SOE_EMPTY_AUDIO",
                    "音频为空: " + request.audioPath(), elapsed(start));
        }

        int maxSeconds = request.mode() == EvalMode.PARAGRAPH
                ? MAX_SECONDS_PARAGRAPH : MAX_SECONDS_WORD_OR_SENTENCE;
        if (pcm.length > (long) maxSeconds * BYTES_PER_SECOND) {
            return EvalResult.failure(name(), request.clipId(), "SOE_AUDIO_TOO_LONG",
                    "音频超过 " + maxSeconds + " 秒，请按句切分后再评测", elapsed(start));
        }

        float scoreCoeff = request.scoreCoeff() == null ? 1.0f : request.scoreCoeff().floatValue();
        if (scoreCoeff < 1.0f || scoreCoeff > 4.0f) {
            throw new IllegalArgumentException("scoreCoeff 必须在 1.0–4.0 之间，当前: " + scoreCoeff);
        }

        int chunkCount = (pcm.length + CHUNK_SIZE - 1) / CHUNK_SIZE;
        if (chunkCount > MAX_CHUNKS) {
            return EvalResult.failure(name(), request.clipId(), "SOE_TOO_MANY_CHUNKS",
                    "音频分片数超过上限 " + MAX_CHUNKS, elapsed(start));
        }

        Credential credential = new Credential(secretId, secretKey);
        SoeClient client = new SoeClient(credential, region);

        InitOralProcessRequest init = new InitOralProcessRequest();
        init.setSessionId(UUID.randomUUID().toString());
        init.setRefText(request.referenceText());
        init.setWorkMode(0L);
        init.setEvalMode(toEvalMode(request.mode()));
        init.setScoreCoeff(scoreCoeff);

        InitOralProcessResponse initResponse = client.InitOralProcess(init);
        if (initResponse == null || initResponse.getSessionId() == null
                || initResponse.getSessionId().isBlank()) {
            return EvalResult.failure(name(), request.clipId(), "SOE_INIT_FAILED",
                    "InitOralProcess 未返回 SessionId", elapsed(start));
        }
        String sessionId = initResponse.getSessionId();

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
            transmit.setUserVoiceData(Base64.getEncoder().encodeToString(
                    Arrays.copyOfRange(pcm, from, to)));

            TransmitOralProcessResponse response = client.TransmitOralProcess(transmit);
            if (response != null && "Failed".equalsIgnoreCase(response.getStatus())) {
                return EvalResult.failure(name(), request.clipId(), "SOE_FAILED",
                        "腾讯评测失败，requestId=" + response.getRequestId(), elapsed(start));
            }
            if (last) {
                lastResponse = response;
            }
        }

        if (lastResponse == null) {
            return EvalResult.failure(name(), request.clipId(), "SOE_EMPTY_RESPONSE",
                    "末帧没有返回结果", elapsed(start));
        }
        return TencentResultMapper.toResult(name(), request.clipId(), lastResponse, elapsed(start));
    }

    private static long toEvalMode(EvalMode mode) {
        return switch (mode) {
            case WORD -> 0L;
            case SENTENCE -> 1L;
            case PARAGRAPH -> 2L;
        };
    }

    private static long elapsed(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
