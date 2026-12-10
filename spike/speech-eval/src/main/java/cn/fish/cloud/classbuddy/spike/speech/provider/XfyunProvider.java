package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.audio.AudioNormalizer;
import cn.fish.cloud.classbuddy.spike.speech.io.JsonSupport;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalMode;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalRequest;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 科大讯飞 ISE（英文单词/句子/篇章）适配器。
 *
 * <p>WebSocket 流式：首帧 ssb 上传参数，随后 auw 音频帧（aus 1/2/4），
 * 收到 data.status=2 后解析 Base64 XML。音频要求 16kHz/16bit/单声道 PCM，
 * 会话 ≤5 分钟。</p>
 */
public class XfyunProvider implements SpeechEvalProvider {

    /** 约 400ms 的 16k/16bit/mono PCM，远低于单帧 19200B 上限。 */
    static final int CHUNK_SIZE = 12800;
    static final int BYTES_PER_SECOND = 16000 * 2;
    static final int MAX_SECONDS = 5 * 60;

    private final String appId;
    private final String apiKey;
    private final String apiSecret;
    private final AudioNormalizer audioNormalizer = new AudioNormalizer();
    private final ObjectMapper mapper = JsonSupport.MAPPER;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public XfyunProvider(String appId, String apiKey, String apiSecret) {
        this.appId = appId;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    @Override
    public String name() {
        return "xfyun";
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
            return EvalResult.failure(name(), request.clipId(), "ISE_EXCEPTION",
                    e.getClass().getSimpleName() + ": " + e.getMessage(), elapsed(start));
        }
    }

    private EvalResult doEvaluate(EvalRequest request, long start) throws Exception {
        byte[] pcm = audioNormalizer.readPcm(request.audioPath());
        if (pcm.length == 0) {
            return EvalResult.failure(name(), request.clipId(), "ISE_EMPTY_AUDIO",
                    "音频为空: " + request.audioPath(), elapsed(start));
        }
        if (pcm.length > (long) MAX_SECONDS * BYTES_PER_SECOND) {
            return EvalResult.failure(name(), request.clipId(), "ISE_AUDIO_TOO_LONG",
                    "音频超过 " + MAX_SECONDS + " 秒，请按句切分后再评测", elapsed(start));
        }
        if (request.referenceText() == null || request.referenceText().isBlank()) {
            return EvalResult.failure(name(), request.clipId(), "ISE_EMPTY_REFERENCE",
                    "参考文本为空", elapsed(start));
        }

        String url = new XfyunSigner(apiKey, apiSecret).buildUrl(ZonedDateTime.now());
        CompletableFuture<String> xmlFuture = new CompletableFuture<>();
        StringBuilder textBuffer = new StringBuilder();

        WebSocket socket = httpClient.newWebSocketBuilder()
                .buildAsync(URI.create(url), new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket webSocket) {
                        webSocket.request(1);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        textBuffer.append(data);
                        if (last) {
                            String payload = textBuffer.toString();
                            textBuffer.setLength(0);
                            handleMessage(payload, xmlFuture);
                        }
                        webSocket.request(1);
                        return null;
                    }

                    @Override
                    public void onError(WebSocket webSocket, Throwable error) {
                        xmlFuture.completeExceptionally(error);
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                        if (!xmlFuture.isDone()) {
                            xmlFuture.completeExceptionally(new IllegalStateException(
                                    "WebSocket 已关闭: " + statusCode + " " + reason));
                        }
                        return null;
                    }
                }).join();

        try {
            socket.sendText(firstFrame(request), true).join();
            int chunkCount = (pcm.length + CHUNK_SIZE - 1) / CHUNK_SIZE;
            for (int i = 0; i < chunkCount; i++) {
                int from = i * CHUNK_SIZE;
                int to = Math.min(pcm.length, from + CHUNK_SIZE);
                boolean last = i == chunkCount - 1;
                int aus = last ? 4 : (i == 0 ? 1 : 2);
                int status = last ? 2 : 1;
                socket.sendText(audioFrame(aus, status, pcm, from, to), true).join();
            }

            String xml = xmlFuture.get(60, TimeUnit.SECONDS);
            return XfyunXmlParser.parse(name(), request.clipId(), xml, elapsed(start));
        } catch (TimeoutException e) {
            socket.abort();
            return EvalResult.failure(name(), request.clipId(), "ISE_TIMEOUT",
                    "讯飞评测超时（60秒）", elapsed(start));
        } catch (ExecutionException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            return EvalResult.failure(name(), request.clipId(), "ISE_ERROR",
                    cause.getClass().getSimpleName() + ": " + cause.getMessage(), elapsed(start));
        } finally {
            try {
                socket.sendClose(WebSocket.NORMAL_CLOSURE, "done").join();
            } catch (Exception ignored) {
                // 服务端可能已先关闭
            }
        }
    }

    private void handleMessage(String payload, CompletableFuture<String> xmlFuture) {
        try {
            JsonNode root = mapper.readTree(payload);
            int code = root.path("code").asInt(-1);
            if (code != 0) {
                xmlFuture.completeExceptionally(new IllegalStateException(
                        "讯飞返回 code=" + code + ", message=" + root.path("message").asText()));
                return;
            }
            if (root.path("data").path("status").asInt() == 2) {
                String base64 = root.path("data").path("data").asText();
                xmlFuture.complete(new String(Base64.getDecoder().decode(base64),
                        StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            xmlFuture.completeExceptionally(e);
        }
    }

    private String firstFrame(EvalRequest request) throws Exception {
        Map<String, Object> business = new LinkedHashMap<>();
        business.put("sub", "ise");
        business.put("ent", "en_vip");
        business.put("category", category(request.mode()));
        business.put("cmd", "ssb");
        business.put("aue", "raw");
        business.put("auf", "audio/L16;rate=16000");
        business.put("text", request.referenceText());

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("common", Map.of("app_id", appId));
        root.put("business", business);
        root.put("data", Map.of("status", 0));
        return mapper.writeValueAsString(root);
    }

    private String audioFrame(int aus, int status, byte[] pcm, int from, int to) throws Exception {
        Map<String, Object> business = new LinkedHashMap<>();
        business.put("cmd", "auw");
        business.put("aus", aus);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", status);
        data.put("data", Base64.getEncoder().encodeToString(
                java.util.Arrays.copyOfRange(pcm, from, to)));

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("business", business);
        root.put("data", data);
        return mapper.writeValueAsString(root);
    }

    private static String category(EvalMode mode) {
        return switch (mode) {
            case WORD -> "read_word";
            case SENTENCE -> "read_sentence";
            case PARAGRAPH -> "read_chapter";
        };
    }

    private static long elapsed(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
