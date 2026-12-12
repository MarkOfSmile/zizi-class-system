package cn.fish.cloud.classbuddy.core.lesson.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.audio.AudioTranscoder;
import cn.fish.cloud.classbuddy.core.audio.SentenceTimingAligner;
import cn.fish.cloud.classbuddy.core.audio.entity.SentenceAlignment;
import cn.fish.cloud.classbuddy.core.audio.entity.SentenceTiming;
import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.entity.SignedLinkDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadRegistrationDTO;
import cn.fish.cloud.classbuddy.core.lesson.LessonAudioCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioLinkDTO;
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
import java.nio.file.StandardCopyOption;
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

    private static final String TEMP_PREFIX = "lesson-audio-";

    private static final String TEMP_DEFAULT_SUFFIX = ".tmp";

    private final LessonDb lessonDb;

    private final LessonSentenceDb lessonSentenceDb;

    private final TextbookDb textbookDb;

    private final FileCoreService fileCoreService;

    private final AudioTranscoder audioTranscoder;

    private final SentenceTimingAligner sentenceTimingAligner;

    private final TransactionTemplate transactionTemplate;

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

    private void validateAudio(String originalFileName, long size) {
        if (size <= 0 || size > MAX_AUDIO_SIZE) {
            throw TextbookErrorCode.AUDIO_FORMAT_NOT_SUPPORTED.toException();
        }
        if (!SUPPORTED_EXTENSIONS.contains(extensionOf(originalFileName))) {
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

    /**
     * 在事务内写入音频元数据与句子时间。
     */
    private AdminLessonDTO applyUpload(Long lessonId, UploadRegistrationDTO registration, long durationMs,
                                       List<LessonSentenceEntity> sentences, SentenceAlignment alignment,
                                       boolean aligned) {
        LessonEntity latest = requireLesson(lessonId);
        latest.setAudioFileId(registration.fileId());
        latest.setAudioFileName(registration.fileName());
        latest.setAudioContentType(registration.contentType());
        latest.setAudioSize(registration.size());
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

    /**
     * 把存储中的音频读成带扩展名的临时文件，供转码器按扩展名判断格式。
     */
    private Path materialize(String fileId, String fileName) {
        Path tempFile = null;
        try {
            String extension = extensionOf(fileName);
            tempFile = Files.createTempFile(TEMP_PREFIX, extension.isEmpty() ? TEMP_DEFAULT_SUFFIX : "." + extension);
            try (InputStream inputStream = fileCoreService.openInputStream(fileId)) {
                Files.copy(inputStream, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return tempFile;
        }
        catch (IOException e) {
            deleteTempFile(tempFile);
            throw processFailed("读取上传音频失败", e);
        }
        catch (RuntimeException e) {
            deleteTempFile(tempFile);
            throw e;
        }
    }

    /**
     * 转码并定位每句时间；转码产物在本方法内清理。
     */
    private Transcoded transcode(Long lessonId, Path source, UploadRegistrationDTO registration) {
        Path wav = audioTranscoder.toPcmWav(source, registration.fileName(), registration.contentType());
        try {
            List<LessonSentenceEntity> sentences = lessonSentenceDb.queryByLesson(lessonId);
            SentenceAlignment alignment = sentenceTimingAligner.align(audioTranscoder.readPcm(wav),
                    sentences.stream().map(LessonSentenceEntity::getText).toList());
            return new Transcoded(audioTranscoder.durationMs(wav), sentences, alignment);
        }
        finally {
            if (!wav.equals(source)) {
                audioTranscoder.cleanup(wav);
            }
        }
    }

    private void deleteTempFile(Path tempFile) {
        if (tempFile == null) {
            return;
        }
        try {
            Files.deleteIfExists(tempFile);
        }
        catch (IOException e) {
            log.warn("删除示范音频临时文件失败，file={}", tempFile, e);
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

    @Override
    public UploadGrantDTO requestUpload(Long lessonId, String fileName, String contentType, long size, Long issuer) {
        requireLesson(lessonId);
        validateAudio(fileName, size);
        return fileCoreService.grantUpload(fileName, contentType, size, issuer);
    }

    @Override
    public AudioUploadDTO completeUpload(Long lessonId, String uploadToken, Long user) {
        UploadRegistrationDTO registration = fileCoreService.resolveUpload(uploadToken, user);
        LessonEntity lesson = requireLesson(lessonId);
        validateAudio(registration.fileName(), registration.size());
        String newFileId = registration.fileId();
        String oldFileId = lesson.getAudioFileId();
        fileCoreService.promoteUpload(newFileId, registration.size());
        Path source = null;
        try {
            source = materialize(newFileId, registration.fileName());
            Transcoded transcoded = transcode(lessonId, source, registration);
            boolean aligned = !transcoded.alignment().timings().isEmpty()
                    && transcoded.alignment().timings().size() == transcoded.sentences().size();
            AdminLessonDTO result = transactionTemplate.execute(status -> applyUpload(lessonId, registration,
                    transcoded.durationMs(), transcoded.sentences(), transcoded.alignment(), aligned));
            if (oldFileId != null && !oldFileId.equals(newFileId)) {
                deleteAudioQuietly(oldFileId);
            }
            return new AudioUploadDTO(result, aligned ? transcoded.alignment().estimatedCount() : 0);
        }
        catch (RuntimeException e) {
            deleteAudioQuietly(newFileId);
            throw e;
        }
        finally {
            deleteTempFile(source);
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
    public AudioLinkDTO audioLink(Long lessonId) {
        LessonEntity lesson = requireLesson(lessonId);
        String fileId = lesson.getAudioFileId();
        if (!LessonConverter.isAudioReady(lesson) || !hasText(fileId) || !fileCoreService.exists(fileId)) {
            throw TextbookErrorCode.AUDIO_NOT_READY.toException();
        }
        String contentType = resolveContentType(lesson);
        SignedLinkDTO link = fileCoreService.signDownload(fileId, contentType);
        Long storedSize = lesson.getAudioSize();
        long size = storedSize != null && storedSize > 0 ? storedSize : fileCoreService.size(fileId);
        return new AudioLinkDTO(fileId, link.url(), link.expiresAt(), size, contentType,
                lesson.getAudioDurationMs(), lesson.getAudioFileName());
    }

    /**
     * 转码定位结果。
     *
     * @param durationMs 音频时长（毫秒）
     * @param sentences  课文句子
     * @param alignment  每句时间
     */
    private record Transcoded(long durationMs, List<LessonSentenceEntity> sentences, SentenceAlignment alignment) {
    }
}
