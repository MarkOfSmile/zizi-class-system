package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechCredentialDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;

/**
 * 语音评测核心服务。
 *
 * <p>服务器不再接收录音：只签发端侧评测凭证，并解析手机上报的厂商原始结果。</p>
 */
public interface SpeechCoreService {

    /**
     * 为当前用户签发一次端侧评测凭证。
     *
     * @param userId 当前用户 id
     * @return mock 标记或 STS 临时凭证与评测参数
     */
    SpeechCredentialDTO credential(Long userId);

    /**
     * 解析一次评测的厂商原始结果。
     *
     * @param referenceText 参考句
     * @param rawResult     SDK 原始 JSON 字符串
     * @param purpose       评测用途
     * @return 分数、问题词、逐词状态与多读处数
     */
    SpeechEvaluationDTO parseResult(String referenceText, String rawResult, SpeechPurpose purpose);

    /**
     * 解析一次整段评测的完整报告。
     *
     * <p>参考文本去空白后需非空且不超过 5000 字，原始结果序列化后不超过 512KB。</p>
     *
     * @param referenceText 参考文本
     * @param rawResult     SDK 原始 JSON 字符串
     * @return 总分、三维度、逐句、逐词与音素
     */
    SpeechReportDTO parseReport(String referenceText, String rawResult);
}
