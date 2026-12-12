package cn.fish.cloud.classbuddy.core.speech.impl;

import cn.fish.cloud.classbuddy.core.speech.support.StsTokenClient;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.sts.v20180813.StsClient;
import com.tencentcloudapi.sts.v20180813.models.Credentials;
import com.tencentcloudapi.sts.v20180813.models.GetFederationTokenRequest;
import com.tencentcloudapi.sts.v20180813.models.GetFederationTokenResponse;
import org.springframework.stereotype.Component;

/**
 * 腾讯云 STS 临时凭证客户端实现。
 *
 * <p>调用 {@code GetFederationToken} 签发只授权口语评测流的临时凭证；
 * 每次调用构造客户端，异常由凭证服务转换为 18002。</p>
 */
@Component
public class TencentStsTokenClient implements StsTokenClient {

    /** 连接超时（秒） */
    private static final int CONNECT_TIMEOUT_SECONDS = 5;

    /** 读取超时（秒） */
    private static final int READ_TIMEOUT_SECONDS = 10;

    @Override
    public StsToken issue(StsTokenRequest request) throws Exception {
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setConnTimeout(CONNECT_TIMEOUT_SECONDS);
        httpProfile.setReadTimeout(READ_TIMEOUT_SECONDS);
        httpProfile.setWriteTimeout(READ_TIMEOUT_SECONDS);
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);
        StsClient client = new StsClient(new Credential(request.secretId(), request.secretKey()),
                request.region(), clientProfile);

        GetFederationTokenRequest tokenRequest = new GetFederationTokenRequest();
        tokenRequest.setName(request.name());
        tokenRequest.setPolicy(request.policy());
        tokenRequest.setDurationSeconds((long) request.durationSeconds());
        GetFederationTokenResponse response = client.GetFederationToken(tokenRequest);
        Credentials credentials = response == null ? null : response.getCredentials();
        if (credentials == null || isBlank(credentials.getTmpSecretId())
                || isBlank(credentials.getTmpSecretKey()) || isBlank(credentials.getToken())) {
            throw new IllegalStateException("STS 未返回有效临时凭证");
        }
        return new StsToken(credentials.getTmpSecretId(), credentials.getTmpSecretKey(),
                credentials.getToken(), response.getExpiredTime());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
