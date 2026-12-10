package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalRequest;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;

/**
 * 语音评测服务提供方 SPI。
 *
 * <p>core 只依赖本接口；具体厂商（mock / 腾讯云 SOE）由配置装配，结果统一为
 * {@link SpeechEvalResult}，上层按 18xxx 错误码转换。</p>
 */
public interface SpeechEvalProvider {

    /**
     * 提供方名称，用于日志与配置匹配。
     *
     * @return 名称
     */
    String name();

    /**
     * 执行一次句子模式评测。
     *
     * @param request 评测请求
     * @return 评测结果；服务失败返回 success=false 的结果，不抛异常
     */
    SpeechEvalResult evaluate(SpeechEvalRequest request);
}