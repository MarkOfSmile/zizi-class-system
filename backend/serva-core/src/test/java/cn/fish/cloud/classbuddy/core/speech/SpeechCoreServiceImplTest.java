package cn.fish.cloud.classbuddy.core.speech;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.audio.AudioTranscoder;
import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvalResult;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWord;
import cn.fish.cloud.classbuddy.core.speech.impl.SpeechCoreServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 语音评测核心服务单元测试：参数/时长校验、结果映射、错词过滤与临时文件清理。
 */
@ExtendWith(MockitoExtension.class)
class SpeechCoreServiceImplTest {

    private static final Path SOURCE = Paths.get("source.wav");

    private static final int ONE_SECOND_PCM_BYTES = 32000;

    @Mock
    private AudioTranscoder audioTranscoder;

    @Mock
    private SpeechEvalProvider speechEvalProvider;

    private SpeechCoreServiceImpl speechCoreService;

    @BeforeEach
    void setUp() {
        speechCoreService = new SpeechCoreServiceImpl(audioTranscoder, speechEvalProvider);
    }

    @Test
    void shouldMapSuccessResultAndFilterErrorWords() {
        stubValidAudio(SOURCE, ONE_SECOND_PCM_BYTES, 1000L);
        when(speechEvalProvider.evaluate(any())).thenReturn(SpeechEvalResult.success(88.6,
                List.of(new SpeechWord("hello", "hello", 50.0, null, IssueType.MISREAD),
                        new SpeechWord("hello", "hello", 50.0, null, IssueType.MISREAD),
                        new SpeechWord("cat", "cat", 88.0, null, IssueType.NONE),
                        new SpeechWord("dog", "dog", 50.0, null, IssueType.MISSING),
                        new SpeechWord(" ", " ", 50.0, null, IssueType.EXTRA),
                        new SpeechWord("bird", "bird", 50.0, null, IssueType.EXTRA))));

        SpeechEvaluationDTO result = evaluate();

        assertEquals(89, result.getScore());
        assertEquals(List.of("hello", "dog", "bird"),
                result.getErrorWords().stream().map(word -> word.getWord()).toList());
        assertEquals(List.of("MISREAD", "MISSING", "EXTRA"),
                result.getErrorWords().stream().map(word -> word.getType()).toList());
        verify(audioTranscoder, never()).cleanup(any());
    }

    @Test
    void shouldCleanTranscodedWav() {
        Path converted = Paths.get("converted.wav");
        stubValidAudio(converted, ONE_SECOND_PCM_BYTES, 1000L);
        when(speechEvalProvider.evaluate(any())).thenReturn(SpeechEvalResult.success(88.0, List.of()));

        assertEquals(88, evaluate().getScore());

        verify(audioTranscoder).cleanup(converted);
    }

    @Test
    void shouldRejectInvalidParameters() {
        assertCode("18006", () -> speechCoreService.evaluate(1L, null, 1, "hello", SOURCE, "a.wav",
                "audio/wav", 10L));
        assertCode("18006", () -> speechCoreService.evaluate(1L, 2L, null, "hello", SOURCE, "a.wav",
                "audio/wav", 10L));
        assertCode("18006", () -> speechCoreService.evaluate(1L, 2L, 0, "hello", SOURCE, "a.wav",
                "audio/wav", 10L));
        assertCode("18006", () -> speechCoreService.evaluate(1L, 2L, 1, " ", SOURCE, "a.wav",
                "audio/wav", 10L));
        assertCode("18006", () -> speechCoreService.evaluate(1L, 2L, 1, "x".repeat(501), SOURCE, "a.wav",
                "audio/wav", 10L));

        verifyNoInteractions(audioTranscoder, speechEvalProvider);
    }

    @Test
    void shouldRejectEmptyAudioBySize() {
        assertCode("18001", () -> speechCoreService.evaluate(1L, 2L, 1, "hello", SOURCE, "a.wav",
                "audio/wav", 0L));

        verifyNoInteractions(audioTranscoder, speechEvalProvider);
    }

    @Test
    void shouldRejectEmptyPcmAndShortAudio() {
        stubValidAudio(SOURCE, 0, 0L);
        assertCode("18001", this::evaluate);

        stubValidAudio(SOURCE, ONE_SECOND_PCM_BYTES, 499L);
        assertCode("18003", this::evaluate);

        verifyNoInteractions(speechEvalProvider);
    }

    @Test
    void shouldRejectTooLongAudio() {
        stubValidAudio(SOURCE, ONE_SECOND_PCM_BYTES, 25001L);

        assertCode("18005", this::evaluate);

        verifyNoInteractions(speechEvalProvider);
    }

    @Test
    void shouldMapTranscodeFailureTo18004() {
        when(audioTranscoder.toPcmWav(any(), any(), any()))
                .thenThrow(TextbookErrorCode.AUDIO_PROCESS_FAILED.toException());

        assertCode("18004", this::evaluate);

        verifyNoInteractions(speechEvalProvider);
    }

    @Test
    void shouldMapProviderFailureAndRejection() {
        stubValidAudio(SOURCE, ONE_SECOND_PCM_BYTES, 1000L);

        when(speechEvalProvider.evaluate(any())).thenReturn(SpeechEvalResult.failure("SOE_FAILED", "failed"));
        assertCode("18002", this::evaluate);

        when(speechEvalProvider.evaluate(any())).thenReturn(SpeechEvalResult.rejected("SOE_REJECTED", "rejected"));
        assertCode("18003", this::evaluate);

        when(speechEvalProvider.evaluate(any())).thenReturn(SpeechEvalResult.success(null, List.of()));
        assertCode("18003", this::evaluate);

        when(speechEvalProvider.evaluate(any())).thenThrow(new IllegalStateException("boom"));
        assertCode("18002", this::evaluate);
    }

    @Test
    void shouldClampScoreToRange() {
        stubValidAudio(SOURCE, ONE_SECOND_PCM_BYTES, 1000L);

        when(speechEvalProvider.evaluate(any())).thenReturn(SpeechEvalResult.success(101.6, List.of()));
        assertEquals(100, evaluate().getScore());

        when(speechEvalProvider.evaluate(any())).thenReturn(SpeechEvalResult.success(-0.6, List.of()));
        assertEquals(0, evaluate().getScore());
    }

    private void stubValidAudio(Path wavPath, int pcmBytes, long durationMs) {
        when(audioTranscoder.toPcmWav(SOURCE, "answer.wav", "audio/wav")).thenReturn(wavPath);
        when(audioTranscoder.readPcm(wavPath)).thenReturn(new byte[pcmBytes]);
        when(audioTranscoder.durationMs(wavPath)).thenReturn(durationMs);
    }

    private SpeechEvaluationDTO evaluate() {
        return speechCoreService.evaluate(1L, 2L, 1, "hello world", SOURCE, "answer.wav", "audio/wav", 10L);
    }

    private static void assertCode(String code, Executable executable) {
        BusinessException exception = assertThrows(BusinessException.class, executable);
        assertEquals(code, exception.getCode());
    }
}
