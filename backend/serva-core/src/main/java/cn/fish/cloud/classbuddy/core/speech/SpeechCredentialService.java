package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechCredentialDTO;

/**
 * 端侧评测凭证服务。
 *
 * <p>按配置返回 mock 标记，或签发只授权口语评测流的腾讯云 STS 临时凭证。</p>
 */
public interface SpeechCredentialService {

    /**
     * 为当前用户签发一次评测凭证。
     *
     * @param userId 当前用户 id
     * @return 评测凭证
     */
    SpeechCredentialDTO credential(Long userId);
}
