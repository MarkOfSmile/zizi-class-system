package cn.fish.cloud.classbuddy.file.util;

import cn.fish.cloud.classbuddy.file.operate.LinkTokenException;
import com.alibaba.fastjson2.JSON;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 签名令牌编解码：{@code base64url(载荷 JSON).base64url(HMAC-SHA256)}。
 *
 * <p>只负责签名与过期校验，不含业务字段含义；上传登记凭证与本地签名直链共用。</p>
 */
public final class SignedTokenCodec {

    /** 过期时间在载荷中的键：epoch 毫秒 */
    public static final String EXPIRES_KEY = "exp";

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private static final String TOKEN_SEPARATOR = ".";

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private SignedTokenCodec() {
    }

    /**
     * 签发签名令牌。
     *
     * @param secret          签名密钥
     * @param payload         载荷字段
     * @param expiresAtMillis 过期时间（epoch 毫秒）
     * @return 签名令牌
     */
    public static String issue(String secret, Map<String, ?> payload, long expiresAtMillis) {
        Map<String, Object> claims = new LinkedHashMap<>(payload);
        claims.put(EXPIRES_KEY, expiresAtMillis);
        String body = ENCODER.encodeToString(JSON.toJSONString(claims).getBytes(StandardCharsets.UTF_8));
        return body + TOKEN_SEPARATOR + ENCODER.encodeToString(sign(secret, body));
    }

    /**
     * 校验签名与过期时间并返回载荷。
     *
     * @param secret     签名密钥
     * @param token      签名令牌
     * @param nowMillis  当前时间（epoch 毫秒）
     * @return 载荷字段
     * @throws LinkTokenException 令牌格式不合法、签名不符或已过期
     */
    public static Map<String, Object> verify(String secret, String token, long nowMillis) {
        if (token == null || token.isBlank()) {
            throw new LinkTokenException("签名令牌为空");
        }
        int separator = token.indexOf(TOKEN_SEPARATOR);
        if (separator <= 0 || separator == token.length() - 1) {
            throw new LinkTokenException("签名令牌格式不合法");
        }
        String body = token.substring(0, separator);
        byte[] signature = decode(token.substring(separator + 1));
        if (!MessageDigest.isEqual(sign(secret, body), signature)) {
            throw new LinkTokenException("签名令牌校验失败");
        }
        Map<String, Object> claims = parse(decode(body));
        Object expiresAt = claims.get(EXPIRES_KEY);
        if (!(expiresAt instanceof Number number) || number.longValue() < nowMillis) {
            throw new LinkTokenException("签名令牌已过期");
        }
        return claims;
    }

    private static byte[] sign(String secret, String body) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        }
        catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("签名令牌计算失败", e);
        }
    }

    private static byte[] decode(String segment) {
        try {
            return DECODER.decode(segment);
        }
        catch (IllegalArgumentException e) {
            throw new LinkTokenException("签名令牌格式不合法");
        }
    }

    private static Map<String, Object> parse(byte[] json) {
        Map<String, Object> claims;
        try {
            claims = JSON.parseObject(new String(json, StandardCharsets.UTF_8));
        }
        catch (RuntimeException e) {
            throw new LinkTokenException("签名令牌格式不合法");
        }
        if (claims == null) {
            throw new LinkTokenException("签名令牌格式不合法");
        }
        return claims;
    }
}
