package cn.fish.cloud.classbuddy.spike.speech.provider;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * 讯飞 ISE WebSocket 鉴权签名。
 *
 * <p>签名串固定为 host/date/request-line 三行，HMAC-SHA256 后 Base64；
 * 再把 api_key/algorithm/headers/signature 拼成 authorization_origin 并二次 Base64。</p>
 */
public final class XfyunSigner {

    public static final String HOST = "ise-api.xfyun.cn";
    public static final String PATH = "/v2/open-ise";

    private final String apiKey;
    private final String apiSecret;

    public XfyunSigner(String apiKey, String apiSecret) {
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    public String buildUrl(ZonedDateTime dateTime) {
        String date = formatDate(dateTime);
        String signature = signature(date, apiSecret);
        String authorizationOrigin = "api_key=\"" + apiKey + "\","
                + "algorithm=\"hmac-sha256\","
                + "headers=\"host date request-line\","
                + "signature=\"" + signature + "\"";
        String authorization = Base64.getEncoder()
                .encodeToString(authorizationOrigin.getBytes(StandardCharsets.UTF_8));
        return "wss://" + HOST + PATH
                + "?authorization=" + urlEncode(authorization)
                + "&date=" + urlEncode(date)
                + "&host=" + HOST;
    }

    public static String formatDate(ZonedDateTime dateTime) {
        return DateTimeFormatter.RFC_1123_DATE_TIME.format(
                dateTime.withZoneSameInstant(ZoneOffset.UTC));
    }

    static String signatureOrigin(String date) {
        return "host: " + HOST + "\n"
                + "date: " + date + "\n"
                + "GET " + PATH + " HTTP/1.1";
    }

    static String signature(String date, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(
                    mac.doFinal(signatureOrigin(date).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("讯飞签名失败", e);
        }
    }

    static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
