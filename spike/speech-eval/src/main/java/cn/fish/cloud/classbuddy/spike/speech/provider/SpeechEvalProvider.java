package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalRequest;
import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;

/**
 * 厂商评测 Provider SPI。Phase 1b 增加讯飞 / 腾讯实现。
 */
public interface SpeechEvalProvider {

    String name();

    /** 是否需要真实音频文件。 */
    boolean requiresAudio();

    EvalResult evaluate(EvalRequest request);
}
