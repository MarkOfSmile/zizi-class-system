package cn.fish.cloud.classbuddy.core.speech.support;

/**
 * 腾讯云 STS 临时凭证客户端。
 *
 * <p>以函数接口暴露签发能力，便于凭证服务单测注入桩实现；
 * 生产实现见 {@code TencentStsTokenClient}。</p>
 */
@FunctionalInterface
public interface StsTokenClient {

    /**
     * 签发临时凭证。
     *
     * @param request 签发参数
     * @return 临时凭证
     * @throws Exception 调用失败
     */
    StsToken issue(StsTokenRequest request) throws Exception;

    /**
     * STS 签发参数。
     *
     * @param secretId        永久 SecretId
     * @param secretKey       永久 SecretKey
     * @param region          地域
     * @param name            凭证名称
     * @param policy          权限策略 JSON
     * @param durationSeconds 有效期（秒）
     */
    record StsTokenRequest(String secretId, String secretKey, String region, String name, String policy,
                           int durationSeconds) {
    }

    /**
     * STS 临时凭证。
     *
     * @param secretId    临时 SecretId
     * @param secretKey   临时 SecretKey
     * @param token       临时 Token
     * @param expiredTime 过期时间（Unix 秒）；未知时为 null
     */
    record StsToken(String secretId, String secretKey, String token, Long expiredTime) {
    }
}
