package cn.fish.cloud.classbuddy.core.lesson.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.audio.AudioTranscoder;
import cn.fish.cloud.classbuddy.core.audio.SentenceTimingAligner;
import cn.fish.cloud.classbuddy.core.audio.entity.SentenceAlignment;
import cn.fish.cloud.classbuddy.core.audio.entity.SentenceTiming;
import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.lesson.LessonAudioCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioStreamDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioUploadDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.TimingInput;
import cn.fish.cloud.classbuddy.core.lesson.support.LessonConverter;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonSentenceDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.TextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 示范音频核心服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LessonAudioCoreServiceImpl implements LessonAudioCoreService {

    /** 单文件大小上限：20MB */
    private static final long MAX_AUDIO_SIZE = 20L * 1024 * 1024;

    /** 支持的音频扩展名 */
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of("mp3", "m4a", "wav");

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private final LessonDb lessonDb;

    private final LessonSentenceDb lessonSentenceDb;

    private final TextbookDb textbookDb;

    private final FileCoreService fileCoreService;

    private final AudioTranscoder audioTranscoder;

    private final SentenceTimingAligner sentenceTimingAligner;

    private final TransactionTemplate transactionTemplate;

    @Override
    public AudioUploadDTO upload(Long lessonId, Path sourceFile, String originalFileName, String contentType,
                                 long size) {
        LessonEntity lesson = requireLesson(lessonId);
        validateAudio(originalFileName, size);
        String oldFileId = lesson.getAudioFileId();
        String newFileId = storeOriginal(sourceFile);
        Path wavPath = null;
        try {
            Path wav = audioTranscoder.toPcmWav(sourceFile, originalFileName, contentType);
            if (!wav.equals(sourceFile)) {
                wavPath = wav;
            }
            long durationMs = audioTranscoder.durationMs(wav);
            byte[] pcm = audioTranscoder.readPcm(wav);
            List<LessonSentenceEntity> sentences = lessonSentenceDb.queryByLesson(lessonId);
            List<String> texts = sentences.stream().map(LessonSentenceEntity::getText).toList();
            SentenceAlignment alignment = sentenceTimingAligner.align(pcm, texts);
            boolean aligned = !alignment.timings().isEmpty() && alignment.timings().size() == sentences.size();
            AdminLessonDTO result = transactionTemplate.execute(status -> applyUpload(lessonId, newFileId,
                    originalFileName, contentType, size, durationMs, sentences, alignment, aligned));
            if (oldFileId != null && !oldFileId.equals(newFileId)) {
                deleteAudioQuietly(oldFileId);
            }
            return new AudioUploadDTO(result, aligned ? alignment.estimatedCount() : 0);
        }
        catch (RuntimeException e) {
            deleteAudioQuietly(newFileId);
            throw e;
        }
        finally {
            if (wavPath != null) {
                audioTranscoder.cleanup(wavPath);
            }
        }
    }

    @Override
    public AdminLessonDTO saveTimings(Long lessonId, List<TimingInput> timings) {
        LessonEntity lesson = requireLesson(lessonId);
        Integer durationMs = lesson.getAudioDurationMs();
        if (!hasText(lesson.getAudioFileId()) || durationMs == null) {
            throw TextbookErrorCode.AUDIO_TIMING_INVALID.toException();
        }
        List<LessonSentenceEntity> sentences = lessonSentenceDb.queryByLesson(lessonId);
        Map<Long, LessonSentenceEntity> sentenceMap = new HashMap<>();
        for (LessonSentenceEntity sentence : sentences) {
            sentenceMap.put(sentence.getId(), sentence);
        }
        validateTimings(timings, sentenceMap, durationMs);
        transactionTemplate.executeWithoutResult(status -> {
            for (TimingInput timing : timings) {
                lessonSentenceDb.updateTiming(timing.sentenceId(), timing.startMs(), timing.endMs());
            }
            lesson.setAudioReady(1);
            if (lessonDb.update(lesson) == 0) {
                throw TextbookErrorCode.LESSON_NOT_FOUND.toException();
            }
        });
        return LessonConverter.toAdmin(lesson, textbookName(lesson), lessonSentenceDb.queryByLesson(lessonId));
    }

    @Override
    public AudioStreamDTO openStream(Long lessonId) {
        LessonEntity lesson = requireLesson(lessonId);
        if (!LessonConverter.isAudioReady(lesson) || !hasText(lesson.getAudioFileId())) {
            throw TextbookErrorCode.AUDIO_NOT_READY.toException();
        }
        String fileId = lesson.getAudioFileId();
        if (!fileCoreService.exists(fileId)) {
            throw TextbookErrorCode.AUDIO_NOT_READY.toException();
        }
        InputStream inputStream;
        try {
            inputStream = fileCoreService.openInputStream(fileId);
        }
        catch (RuntimeException e) {
            throw TextbookErrorCode.AUDIO_NOT_READY.toException();
        }
        long length = resolveLength(lesson, inputStream);
        if (length <= 0) {
            closeQuietly(inputStream);
            throw TextbookErrorCode.AUDIO_NOT_READY.toException();
        }
        return new AudioStreamDTO(inputStream, length, resolveContentType(lesson), lesson.getAudioFileName());
    }

    /**
     * 在事务内写入音频元数据与句子时间。
     */
    private AdminLessonDTO applyUpload(Long lessonId, String fileId, String originalFileName, String contentType,
                                       long size, long durationMs, List<LessonSentenceEntity> sentences,
                                       SentenceAlignment alignment, boolean aligned) {
        LessonEntity latest = requireLesson(lessonId);
        latest.setAudioFileId(fileId);
        latest.setAudioFileName(originalFileName);
        latest.setAudioContentType(contentType);
        latest.setAudioSize(size);
        latest.setAudioDurationMs((int) durationMs);
        latest.setAudioUploadedAt(LocalDateTime.now());
        latest.setAudioReady(aligned ? 1 : 0);
        if (lessonDb.update(latest) == 0) {
            throw TextbookErrorCode.LESSON_NOT_FOUND.toException();
        }
        for (int i = 0; i < sentences.size(); i++) {
            SentenceTiming timing = aligned ? alignment.timings().get(i) : null;
            lessonSentenceDb.updateTiming(sentences.get(i).getId(),
                    timing == null ? null : timing.startMs(),
                    timing == null ? null : timing.endMs());
        }
        return LessonConverter.toAdmin(latest, textbookName(latest), lessonSentenceDb.queryByLesson(lessonId));
    }

    private void validateAudio(String originalFileName, long size) {
        if (size <= 0 || size > MAX_AUDIO_SIZE) {
            throw TextbookErrorCode.AUDIO_FORMAT_NOT_SUPPORTED.toException();
        }
        String extension = extensionOf(originalFileName);
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw TextbookErrorCode.AUDIO_FORMAT_NOT_SUPPORTED.toException();
        }
    }

    private void validateTimings(List<TimingInput> timings, Map<Long, LessonSentenceEntity> sentenceMap,
                                 int durationMs) {
        if (timings == null || timings.size() != sentenceMap.size()) {
            throw TextbookErrorCode.AUDIO_TIMING_INVALID.toException();
        }
        Set<Long> seen = new HashSet<>();
        for (TimingInput timing : timings) {
            if (timing == null || timing.sentenceId() == null || !sentenceMap.containsKey(timing.sentenceId())
                    || !seen.add(timing.sentenceId())) {
                throw TextbookErrorCode.AUDIO_TIMING_INVALID.toException();
            }
            Integer startMs = timing.startMs();
            Integer endMs = timing.endMs();
            if (startMs == null || endMs == null || startMs < 0 || startMs >= endMs || endMs > durationMs) {
                throw TextbookErrorCode.AUDIO_TIMING_INVALID.toException();
            }
        }
    }

    private String storeOriginal(Path sourceFile) {
        try (InputStream inputStream = Files.newInputStream(sourceFile)) {
            return fileCoreService.upload(inputStream);
        }
        catch (IOException e) {
            throw processFailed("读取上传音频失败", e);
        }
    }

    private long resolveLength(LessonEntity lesson, InputStream inputStream) {
        Long storedSize = lesson.getAudioSize();
        if (storedSize != null && storedSize > 0) {
            return storedSize;
        }
        try {
            return inputStream.available();
        }
        catch (IOException e) {
            return 0;
        }
    }

    private String resolveContentType(LessonEntity lesson) {
        if (hasText(lesson.getAudioContentType())) {
            return lesson.getAudioContentType();
        }
        String extension = extensionOf(lesson.getAudioFileName());
        if ("mp3".equals(extension) || "m4a".equals(extension)) {
            return "audio/mpeg";
        }
        return DEFAULT_CONTENT_TYPE;
    }

    private LessonEntity requireLesson(Long id) {
        LessonEntity entity = id == null ? null : lessonDb.queryById(id);
        if (entity == null) {
            throw TextbookErrorCode.LESSON_NOT_FOUND.toException();
        }
        return entity;
    }

    private String textbookName(LessonEntity lesson) {
        TextbookEntity textbook = lesson.getTextbookId() == null ? null : textbookDb.queryById(lesson.getTextbookId());
        return textbook == null ? "" : textbook.getName();
    }

    private static String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static BusinessException processFailed(String detail, Throwable cause) {
        return new BusinessException(TextbookErrorCode.AUDIO_PROCESS_FAILED.getCode(),
                TextbookErrorCode.AUDIO_PROCESS_FAILED.getMessage() + "：" + detail, cause);
    }

    private static void closeQuietly(InputStream inputStream) {
        try {
            inputStream.close();
        }
        catch (IOException ignored) {
            // 关闭流失败不影响错误码返回
        }
    }

    /**
     * 尽力删除音频文件；失败只记录日志。
     */
    private void deleteAudioQuietly(String fileId) {
        if (!hasText(fileId)) {
            return;
        }
        try {
            fileCoreService.delete(fileId);
        }
        catch (RuntimeException e) {
            log.warn("删除示范音频文件失败，fileId={}", fileId, e);
        }
    }
}
