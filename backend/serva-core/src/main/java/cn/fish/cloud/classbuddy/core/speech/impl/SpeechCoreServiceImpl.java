package cn.fish.cloud.classbuddy.core.speech.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.audio.AudioTranscoder;
import cn.fish.cloud.classbuddy.core.errorcode.SpeechErrorCode;
import cn.fish.cloud.classbuddy.core.speech.SpeechCoreService;
import cn.fish.cloud.classbuddy.core.speech.SpeechEvalProvider;
import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalRequest;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 语音评测核心服务实现。
 *
 * <p>负责参数与录音时长校验、转码临时文件清理、厂商结果到 18xxx 错误码的映射，
 * 以及错词过滤与去重。源录音由 Controller 清理，本类只清理转码产生的 WAV。</p>
 */
@Service
@RequiredArgsConstructor
public class SpeechCoreServiceImpl implements SpeechCoreService {

    private static final int REFERENCE_TEXT_MAX_LENGTH = 500;

    private static final long MIN_DURATION_MS = 500L;

    private static final long MAX_DURATION_MS = 25000L;

    private static final int MIN_SCORE = 0;

    private static final int MAX_SCORE = 100;

    private final AudioTranscoder audioTranscoder;

    private final SpeechEvalProvider speechEvalProvider;

    @Override
    public SpeechEvaluationDTO evaluate(Long userId, Long lessonId, Integer sentenceSeq, String referenceText,
                                        Path sourceAudio, String originalFileName, String contentType, long size) {
        String reference = normalizeReferenceText(referenceText);
        if (lessonId == null || sentenceSeq == null || sentenceSeq <= 0) {
            throw SpeechErrorCode.EVAL_PARAM_INVALID.toException();
        }
        if (size <= 0) {
            throw SpeechErrorCode.AUDIO_EMPTY.toException();
        }
        Path wavPath = transcode(sourceAudio, originalFileName, contentType);
        boolean ownsWav = !wavPath.equals(sourceAudio);
        try {
            byte[] pcm = readPcm(wavPath);
            if (pcm.length == 0) {
                throw SpeechErrorCode.AUDIO_EMPTY.toException();
            }
            validateDuration(durationMs(wavPath));
            return toDto(invokeProvider(reference, wavPath));
        }
        finally {
            if (ownsWav) {
                audioTranscoder.cleanup(wavPath);
            }
        }
    }

    /**
     * 规范化并校验参考文本。
     */
    private String normalizeReferenceText(String referenceText) {
        String reference = referenceText == null ? "" : referenceText.trim();
        if (reference.isEmpty() || reference.length() > REFERENCE_TEXT_MAX_LENGTH) {
            throw SpeechErrorCode.EVAL_PARAM_INVALID.toException();
        }
        return reference;
    }

    private Path transcode(Path sourceAudio, String originalFileName, String contentType) {
        try {
            return audioTranscoder.toPcmWav(sourceAudio, originalFileName, contentType);
        }
        catch (BusinessException e) {
            throw SpeechErrorCode.AUDIO_PROCESS_FAILED.toException();
        }
    }

    private byte[] readPcm(Path wavPath) {
        try {
            return audioTranscoder.readPcm(wavPath);
        }
        catch (BusinessException e) {
            throw SpeechErrorCode.AUDIO_PROCESS_FAILED.toException();
        }
    }

    private long durationMs(Path wavPath) {
        try {
            return audioTranscoder.durationMs(wavPath);
        }
        catch (BusinessException e) {
            throw SpeechErrorCode.AUDIO_PROCESS_FAILED.toException();
        }
    }

    private void validateDuration(long durationMs) {
        if (durationMs < MIN_DURATION_MS) {
            throw SpeechErrorCode.AUDIO_NOT_RECOGNIZED.toException();
        }
        if (durationMs > MAX_DURATION_MS) {
            throw SpeechErrorCode.AUDIO_TOO_LONG.toException();
        }
    }

    private SpeechEvalResult invokeProvider(String referenceText, Path wavPath) {
        try {
            return speechEvalProvider.evaluate(new SpeechEvalRequest(referenceText, wavPath, null));
        }
        catch (RuntimeException e) {
            return SpeechEvalResult.failure("PROVIDER_EXCEPTION", e.getMessage());
        }
    }

    /**
     * 把厂商结果转换为业务 DTO；拒绝与失败按 18003/18002 抛出。
     */
    private SpeechEvaluationDTO toDto(SpeechEvalResult result) {
        if (result == null || !result.success()) {
            throw failureException(result);
        }
        if (result.score() == null) {
            throw SpeechErrorCode.AUDIO_NOT_RECOGNIZED.toException();
        }
        return new SpeechEvaluationDTO(roundScore(result.score()), collectErrorWords(result.words()));
    }

    private BusinessException failureException(SpeechEvalResult result) {
        if (result != null && result.rejected()) {
            return SpeechErrorCode.AUDIO_NOT_RECOGNIZED.toException();
        }
        return SpeechErrorCode.EVAL_SERVICE_UNAVAILABLE.toException();
    }

    private int roundScore(double score) {
        long rounded = Math.round(score);
        return (int) Math.max(MIN_SCORE, Math.min(MAX_SCORE, rounded));
    }

    /**
     * 只保留读错/漏读/多读且单词非空的问题词，按单词去重并保持原顺序。
     */
    private List<SpeechErrorWordDTO> collectErrorWords(List<SpeechWord> words) {
        List<SpeechErrorWordDTO> errorWords = new ArrayList<>();
        if (words == null || words.isEmpty()) {
            return errorWords;
        }
        Set<String> seen = new HashSet<>();
        for (SpeechWord word : words) {
            if (word == null || !isErrorType(word.issueType())) {
                continue;
            }
            String text = word.word() == null ? "" : word.word().trim();
            if (text.isEmpty() || !seen.add(text)) {
                continue;
            }
            errorWords.add(new SpeechErrorWordDTO(text, word.issueType().name()));
        }
        return errorWords;
    }

    private static boolean isErrorType(IssueType issueType) {
        return issueType == IssueType.MISREAD || issueType == IssueType.MISSING || issueType == IssueType.EXTRA;
    }
}
