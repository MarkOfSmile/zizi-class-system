package cn.fish.cloud.classbuddy.core.file.support;

import cn.fish.cloud.classbuddy.core.file.entity.UploadRegistrationDTO;
import cn.fish.cloud.classbuddy.file.operate.LinkTokenException;
import cn.fish.cloud.classbuddy.file.util.SignedTokenCodec;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 上传登记凭证编解码：凭证绑定文件 id、文件名、类型、大小与签发人。
 *
 * <p>凭证无状态，有效期与预签名上传地址一致（取 {@code serva.file.upload-link-ttl-seconds}）；
 * 登记成功后临时区对象已转正，同一凭证再次登记时因临时区对象缺失而被拒。</p>
 */
public final class UploadTokenCodec {

    private static final String CLAIM_FILE = "f";

    private static final String CLAIM_NAME = "n";

    private static final String CLAIM_TYPE = "t";

    private static final String CLAIM_SIZE = "s";

    private static final String CLAIM_ISSUER = "u";

    private UploadTokenCodec() {
    }

    /**
     * 签发上传登记凭证。
     *
     * @param secret       签名密钥
     * @param registration 登记信息
     * @param expiresAt    过期时间（epoch 毫秒）
     * @return 上传登记凭证
     */
    public static String issue(String secret, UploadRegistrationDTO registration, long expiresAt) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put(CLAIM_FILE, registration.fileId());
        claims.put(CLAIM_NAME, registration.fileName());
        claims.put(CLAIM_TYPE, registration.contentType());
        claims.put(CLAIM_SIZE, registration.size());
        claims.put(CLAIM_ISSUER, registration.issuer());
        return SignedTokenCodec.issue(secret, claims, expiresAt);
    }

    /**
     * 校验签名与有效期并返回登记信息。
     *
     * @param secret    签名密钥
     * @param token     上传登记凭证
     * @param nowMillis 当前时间（epoch 毫秒）
     * @return 登记信息
     * @throws LinkTokenException 凭证格式不合法、被篡改或已过期
     */
    public static UploadRegistrationDTO verify(String secret, String token, long nowMillis) {
        Map<String, Object> claims = SignedTokenCodec.verify(secret, token, nowMillis);
        Object size = claims.get(CLAIM_SIZE);
        if (!(claims.get(CLAIM_FILE) instanceof String fileId) || !(size instanceof Number)) {
            throw new LinkTokenException("上传登记凭证内容不合法");
        }
        return new UploadRegistrationDTO(fileId, stringOf(claims.get(CLAIM_NAME)),
                stringOf(claims.get(CLAIM_TYPE)), ((Number) size).longValue(), longOf(claims.get(CLAIM_ISSUER)));
    }

    private static String stringOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static Long longOf(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
