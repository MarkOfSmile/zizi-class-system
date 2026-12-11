package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;

import java.nio.file.Path;

/**
 * 语音评测核心服务。
 */
public interface SpeechCoreService {

    /**
     * 对一次句子录音执行转码、时长校验与厂商评测。
     *
     * <p>源录音由调用方负责清理；本服务只清理转码产生的临时 WAV。</p>
     *
     * @param userId           当前用户 id
     * @param lessonId         课文 id
     * @param sentenceSeq      句子序号
     * @param referenceText    参考文本
     * @param sourceAudio      源录音临时文件
     * @param originalFileName 原始文件名，用于判断格式
     * @param contentType      原始 Content-Type，用于判断格式
     * @param size             原始文件大小（字节）
     * @return 评测分数与问题词
     */
    SpeechEvaluationDTO evaluate(Long userId, Long lessonId, Integer sentenceSeq, String referenceText,
                                 Path sourceAudio, String originalFileName, String contentType, long size);

    /**
     * 按指定用途执行评测：作业用途返回参考句全部词的逐词状态。
     *
     * @param userId           当前用户 id
     * @param lessonId         课文 id
     * @param sentenceSeq      句子序号
     * @param referenceText    参考文本
     * @param sourceAudio      源录音临时文件
     * @param originalFileName 原始文件名
     * @param contentType      原始 Content-Type
     * @param size             原始文件大小（字节）
     * @param purpose          评测用途
     * @return 评测分数、逐词状态与问题词
     */
    SpeechEvaluationDTO evaluate(Long userId, Long lessonId, Integer sentenceSeq, String referenceText,
                                 Path sourceAudio, String originalFileName, String contentType, long size,
                                 SpeechPurpose purpose);
}
