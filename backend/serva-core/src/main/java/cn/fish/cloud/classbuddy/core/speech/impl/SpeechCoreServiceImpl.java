package cn.fish.cloud.classbuddy.core.speech.impl;

import cn.fish.cloud.classbuddy.core.errorcode.SpeechErrorCode;
import cn.fish.cloud.classbuddy.core.speech.SpeechCoreService;
import cn.fish.cloud.classbuddy.core.speech.SpeechCredentialService;
import cn.fish.cloud.classbuddy.core.speech.config.SpeechProperties;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechCredentialDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;
import cn.fish.cloud.classbuddy.core.speech.support.SoeReportParser;
import cn.fish.cloud.classbuddy.core.speech.support.SoeResultParser;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * 语音评测核心服务实现。
 *
 * <p>凭证签发委托给 {@link SpeechCredentialService}；逐句解析委托给 {@link SoeResultParser}，
 * 整段报告解析委托给 {@link SoeReportParser}；本类只做参考文本与上报体积的校验。</p>
 */
@Service
public class SpeechCoreServiceImpl implements SpeechCoreService {

    /** 参考句最大字数 */
    private static final int REFERENCE_TEXT_MAX_LENGTH = 500;

    /** 上报结果序列化后的最大字节数 */
    private static final int RESULT_MAX_BYTES = 32 * 1024;

    /** 整段报告参考文本最大字数（去空白后） */
    private static final int REPORT_REFERENCE_TEXT_MAX_LENGTH = 5000;

    /** 整段报告原始结果最大字节数 */
    private static final int REPORT_RESULT_MAX_BYTES = 512 * 1024;

    private final SpeechCredentialService speechCredentialService;

    private final SoeResultParser soeResultParser;

    private final SoeReportParser soeReportParser;

    public SpeechCoreServiceImpl(SpeechProperties speechProperties,
                                 SpeechCredentialService speechCredentialService) {
        this.speechCredentialService = speechCredentialService;
        this.soeResultParser = new SoeResultParser(speechProperties.getWordPassScore());
        this.soeReportParser = new SoeReportParser(speechProperties.getWordPassScore());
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

    @Override
    public SpeechReportDTO parseReport(String referenceText, String rawResult) {
        String reference = referenceText == null ? "" : referenceText.replaceAll("\\s+", "");
        if (reference.isEmpty() || reference.length() > REPORT_REFERENCE_TEXT_MAX_LENGTH) {
            throw SpeechErrorCode.EVAL_PARAM_INVALID.toException();
        }
        if (rawResult != null && rawResult.getBytes(StandardCharsets.UTF_8).length > REPORT_RESULT_MAX_BYTES) {
            throw SpeechErrorCode.EVAL_PARAM_INVALID.toException();
        }
        return soeReportParser.parse(referenceText, rawResult);
    }
}
