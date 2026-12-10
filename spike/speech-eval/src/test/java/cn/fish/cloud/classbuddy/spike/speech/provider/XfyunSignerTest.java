package cn.fish.cloud.classbuddy.spike.speech.provider;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XfyunSignerTest {

    @Test
    void buildsOfficialAuthorization() {
        ZonedDateTime date = ZonedDateTime.of(2025, 12, 9, 7, 35, 43, 0, ZoneOffset.UTC);
        String url = new XfyunSigner("key", "secret").buildUrl(date);

        assertTrue(url.startsWith("wss://ise-api.xfyun.cn/v2/open-ise?authorization="));
        assertFalse(url.contains("+"), "URLEncoder 的 + 必须替换为 %20");

        Map<String, String> query = parseQuery(URI.create(url).getRawQuery());
        assertEquals("Tue, 9 Dec 2025 07:35:43 GMT", query.get("date"));
        assertEquals("ise-api.xfyun.cn", query.get("host"));

        String authorizationOrigin = new String(
                Base64.getDecoder().decode(query.get("authorization")),
                StandardCharsets.UTF_8);
        assertEquals("api_key=\"key\",algorithm=\"hmac-sha256\","
                + "headers=\"host date request-line\","
                + "signature=\"TaQ2JRWt3OkGlAAVowIMzZzuJZMX31YJ44HyKp2lZnQ=\"",
                authorizationOrigin);
    }

    @Test
    void signatureOriginIsThreeLines() {
        assertEquals("""
                host: ise-api.xfyun.cn
                date: Tue, 9 Dec 2025 07:35:43 GMT
                GET /v2/open-ise HTTP/1.1""", XfyunSigner.signatureOrigin(
                "Tue, 9 Dec 2025 07:35:43 GMT"));
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            result.put(key, value);
        }
        return result;
    }
}
