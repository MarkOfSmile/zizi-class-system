package cn.fish.cloud.classbuddy.core.speech.impl;

import cn.fish.cloud.classbuddy.core.errorcode.SpeechErrorCode;
import cn.fish.cloud.classbuddy.core.speech.SpeechCoreService;
import cn.fish.cloud.classbuddy.core.speech.SpeechCredentialService;
import cn.fish.cloud.classbuddy.core.speech.config.SpeechProperties;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechCredentialDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.support.SoeResultParser;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * 语音评测核心服务实现。
 *
 * <p>凭证签发委托给 {@link SpeechCredentialService}；结果解析委托给
 * {@link SoeResultParser}，本类只做参考句与上报体积的校验。</p>
 */
@Service
public class SpeechCoreServiceImpl implements SpeechCoreService {

    /** 参考句最大字数 */
    private static final int REFERENCE_TEXT_MAX_LENGTH = 500;

    /** 上报结果序列化后的最大字节数 */
    private static final int RESULT_MAX_BYTES = 32 * 1024;

    private final SpeechCredentialService speechCredentialService;

    private final SoeResultParser soeResultParser;

    public SpeechCoreServiceImpl(SpeechProperties speechProperties,
                                 SpeechCredentialService speechCredentialService) {
        this.speechCredentialService = speechCredentialService;
        this.soeResultParser = new SoeResultParser(speechProperties.getWordPassScore());
    }

    @Override
    public SpeechCredentialDTO credential(Long userId) {
        return speechCredentialService.credential(userId);
    }

    @Override
    public SpeechEvaluationDTO parseResult(String referenceText, String rawResult, SpeechPurpose purpose) {
        String reference = referenceText == null ? "" : referenceText.trim();
        if (reference.isEmpty() || reference.length() > REFERENCE_TEXT_MAX_LENGTH) {
            throw SpeechErrorCode.EVAL_PARAM_INVALID.toException();
        }
        if (rawResult != null && rawResult.getBytes(StandardCharsets.UTF_8).length > RESULT_MAX_BYTES) {
            throw SpeechErrorCode.EVAL_PARAM_INVALID.toException();
        }
        return soeResultParser.parse(reference, rawResult, purpose);
    }
}
