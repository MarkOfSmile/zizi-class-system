package cn.fish.cloud.classbuddy.core.homework.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.errorcode.HomeworkErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.homework.StudentHomeworkCoreService;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkDetailDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkFileStreamDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkLessonDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkListenTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSentenceDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSpeechResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSummaryDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskResultsDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskSubmitResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ListenLessonStateDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ListenProgressResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SentenceResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SpeechEvaluationCommand;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkAccessSupport;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkPendingSupport;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkSnapshotSupport;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkTaskSupport;
import cn.fish.cloud.classbuddy.core.speech.SpeechCoreService;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechEvaluationDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechPurpose;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordStatusDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkLessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkListenProgressDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkSentenceResultDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkTaskStatusDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkWritingDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkWritingPhotoDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkLessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkListenProgressEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkSentenceResultEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkTaskStatusEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingPhotoEntity;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 学生作业核心服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudentHomeworkCoreServiceImpl implements StudentHomeworkCoreService {

    /** 分页上限 */
    private static final long MAX_PAGE_SIZE = 100;

    /** 书写照片数量上限 */
    private static final int PHOTO_LIMIT = 6;

    /** 单张书写照片大小上限 */
    private static final long PHOTO_MAX_SIZE = 20L * 1024 * 1024;

    private static final Set<String> PHOTO_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    private static final Set<String> PHOTO_CONTENT_TYPES = Set.of("image/jpeg", "image/png");

    private final HomeworkDb homeworkDb;

    private final HomeworkLessonDb homeworkLessonDb;

    private final HomeworkTaskStatusDb homeworkTaskStatusDb;

    private final HomeworkListenProgressDb homeworkListenProgressDb;

    private final HomeworkSentenceResultDb homeworkSentenceResultDb;

    private final HomeworkWritingDb homeworkWritingDb;

    private final HomeworkWritingPhotoDb homeworkWritingPhotoDb;

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final FileCoreService fileCoreService;

    private final SpeechCoreService speechCoreService;

    private final HomeworkAccessSupport homeworkAccessSupport;

    private final HomeworkTaskSupport homeworkTaskSupport;

    private final HomeworkPendingSupport homeworkPendingSupport;

    private final TransactionTemplate transactionTemplate;

    @Override
    public PageData<HomeworkSummaryDTO> listByClass(Long userId, Long classId, long pageNum, long pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw HomeworkErrorCode.PAGE_INVALID.toException();
        }
        ClassMemberEntity member = requireJoinedMember(classId, userId);
        List<HomeworkEntity> homeworks = homeworkDb.queryVisiblePage(classId, member.getJoinedAt(), pageNum,
                pageSize);
        long total = homeworkDb.countVisible(classId, member.getJoinedAt());
        List<HomeworkSummaryDTO> summaries = homeworks.stream()
                .map(homework -> summary(homework, classId, userId))
                .toList();
        return PageData.of(summaries, pageNum, pageSize, total);
    }

    @Override
    public long countPending(Long userId, Long classId) {
        return homeworkPendingSupport.countPending(userId, classId);
    }

    @Override
    public HomeworkDetailDTO detail(Long userId, Long homeworkId) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        List<HomeworkLessonEntity> lessons = homeworkTaskSupport.lessons(homeworkId);
        HomeworkDetailDTO detail = new HomeworkDetailDTO();
        detail.setId(homework.getId());
        detail.setTitle(homework.getTitle());
        detail.setDueAt(homework.getDueAt());
        detail.setPublishedAt(homework.getPublishedAt());
        detail.setWritingRequirement(homework.getWritingRequirement());
        for (ClassEntity clazz : homeworkAccessSupport.targetClasses(homeworkId)) {
            detail.getClassIds().add(clazz.getId());
            detail.getClassNames().add(clazz.getName());
        }
        for (HomeworkLessonEntity snapshot : lessons) {
            detail.getLessons().add(HomeworkSnapshotSupport.toDto(snapshot));
        }
        detail.setListen(homeworkTaskSupport.listenTask(homework, lessons, userId));
        detail.setRead(homeworkTaskSupport.task(homework, lessons, userId, HomeworkTaskSupport.TASK_READ));
        detail.setRecite(homeworkTaskSupport.task(homework, lessons, userId, HomeworkTaskSupport.TASK_RECITE));
        detail.setWriting(homeworkTaskSupport.writing(homework, userId));
        return detail;
    }

    @Override
    public HomeworkFileStreamDTO openAudio(Long userId, Long homeworkId, Long lessonSnapshotId) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        if (userId == null || !userId.equals(homework.getTeacherId())) {
            homeworkAccessSupport.requireVisibleMember(homework, userId);
        }
        HomeworkLessonEntity snapshot = lessonSnapshotId == null ? null
                : homeworkLessonDb.queryById(lessonSnapshotId);
        if (snapshot == null || !homeworkId.equals(snapshot.getHomeworkId())
                || snapshot.getAudioReady() == null || snapshot.getAudioReady() != 1
                || snapshot.getAudioFileId() == null || snapshot.getAudioFileId().isBlank()
                || !fileCoreService.exists(snapshot.getAudioFileId())) {
            throw HomeworkErrorCode.LESSON_SNAPSHOT_UNAVAILABLE.toException();
        }
        long length = snapshot.getAudioSize() == null ? 0 : snapshot.getAudioSize();
        try {
            InputStream input = fileCoreService.openInputStream(snapshot.getAudioFileId());
            if (length <= 0) {
                length = input.available();
            }
            return new HomeworkFileStreamDTO(input, length, contentType(snapshot), snapshot.getAudioFileName());
        }
        catch (IOException | RuntimeException e) {
            throw HomeworkErrorCode.LESSON_SNAPSHOT_UNAVAILABLE.toException();
        }
    }

    @Override
    public ListenProgressResultDTO saveListenProgress(Long userId, Long homeworkId, Long lessonSnapshotId,
                                                      Integer positionMs) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        if (positionMs == null || positionMs < 0) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        HomeworkLessonEntity snapshot = lessonSnapshotId == null ? null
                : homeworkLessonDb.queryById(lessonSnapshotId);
        if (snapshot == null || !homeworkId.equals(snapshot.getHomeworkId())
                || snapshot.getAudioReady() == null || snapshot.getAudioReady() != 1) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        Integer durationMs = snapshot.getAudioDurationMs();
        int position = durationMs != null && durationMs > 0 ? Math.min(positionMs, durationMs) : positionMs;
        HomeworkListenProgressEntity progress = homeworkListenProgressDb.query(homeworkId, userId,
                lessonSnapshotId);
        if (progress == null) {
            progress = new HomeworkListenProgressEntity();
            progress.setHomeworkId(homeworkId);
            progress.setUserId(userId);
            progress.setHomeworkLessonId(lessonSnapshotId);
            progress.setListenedMs(position);
            progress.setCompleted(HomeworkTaskSupport.isListenCompleted(position, durationMs) ? 1 : 0);
            homeworkListenProgressDb.add(progress);
        }
        else {
            int current = progress.getListenedMs() == null ? 0 : progress.getListenedMs();
            int next = Math.max(current, position);
            boolean completed = (progress.getCompleted() != null && progress.getCompleted() == 1)
                    || HomeworkTaskSupport.isListenCompleted(next, durationMs);
            progress.setListenedMs(next);
            progress.setCompleted(completed ? 1 : 0);
            homeworkListenProgressDb.update(progress);
        }
        List<HomeworkLessonEntity> lessons = homeworkTaskSupport.lessons(homeworkId);
        HomeworkListenTaskDTO task = homeworkTaskSupport.listenTask(homework, lessons, userId);
        syncListenTaskStatus(homeworkId, userId, task);
        ListenProgressResultDTO result = new ListenProgressResultDTO();
        for (ListenLessonStateDTO state : task.getLessons()) {
            if (lessonSnapshotId.equals(state.getLessonSnapshotId())) {
                result.setLesson(state);
                break;
            }
        }
        result.setTask(task);
        return result;
    }

    @Override
    public HomeworkSpeechResultDTO evaluate(Long userId, Long homeworkId, SpeechEvaluationCommand command) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        SpeechEvaluationCommand body = command;
        int taskType = body.taskType() == null ? 0 : body.taskType();
        if (taskType != HomeworkTaskSupport.TASK_READ && taskType != HomeworkTaskSupport.TASK_RECITE) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        HomeworkLessonEntity snapshot = body.lessonSnapshotId() == null ? null
                : homeworkLessonDb.queryById(body.lessonSnapshotId());
        if (snapshot == null || !homeworkId.equals(snapshot.getHomeworkId())) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        HomeworkSentenceDTO sentence = HomeworkSnapshotSupport.findSentence(
                HomeworkSnapshotSupport.parse(snapshot.getSentenceSnapshot()), body.seq());
        if (sentence == null) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        String reference = body.referenceText() == null ? "" : body.referenceText().trim();
        if (!reference.isEmpty() && !reference.equals(sentence.getText())) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        SpeechEvaluationDTO evaluation = speechCoreService.evaluate(userId, homeworkId, sentence.getSeq(),
                sentence.getText(), body.sourceAudio(), body.originalFileName(), body.contentType(), body.size(),
                SpeechPurpose.HOMEWORK);
        List<SpeechWordStatusDTO> words = evaluation.getWords() == null ? List.of() : evaluation.getWords();
        List<SpeechErrorWordDTO> problemWords = evaluation.getErrorWords() == null ? List.of()
                : evaluation.getErrorWords();
        int problemCount = 0;
        for (SpeechWordStatusDTO word : words) {
            if (word != null && !"CORRECT".equals(word.getStatus())) {
                problemCount++;
            }
        }
        int correctCount = Math.max(0, words.size() - problemCount);
        LocalDateTime now = LocalDateTime.now();
        HomeworkSentenceResultEntity result = homeworkSentenceResultDb.query(homeworkId, userId, taskType,
                snapshot.getId(), sentence.getSeq());
        String wordsJson = JSON.toJSONString(words);
        String problemsJson = JSON.toJSONString(problemWords);
        if (result == null) {
            result = new HomeworkSentenceResultEntity();
            result.setHomeworkId(homeworkId);
            result.setUserId(userId);
            result.setTaskType(taskType);
            result.setHomeworkLessonId(snapshot.getId());
            result.setSeq(sentence.getSeq());
            result.setTextSnapshot(sentence.getText());
            result.setAttempts(1);
            result.setBestWords(wordsJson);
            result.setBestProblemWords(problemsJson);
            result.setBestProblemCount(problemCount);
            result.setBestCorrectCount(correctCount);
            result.setBestAttemptAt(now);
            result.setLastWords(wordsJson);
            result.setLastAttemptAt(now);
            homeworkSentenceResultDb.add(result);
        }
        else {
            result.setAttempts((result.getAttempts() == null ? 0 : result.getAttempts()) + 1);
            result.setLastWords(wordsJson);
            result.setLastAttemptAt(now);
            if (result.getBestProblemCount() == null || problemCount <= result.getBestProblemCount()) {
                result.setBestWords(wordsJson);
                result.setBestProblemWords(problemsJson);
                result.setBestProblemCount(problemCount);
                result.setBestCorrectCount(correctCount);
                result.setBestAttemptAt(now);
            }
            homeworkSentenceResultDb.update(result);
        }
        touchTaskStatus(homework, userId, taskType);
        HomeworkSpeechResultDTO response = new HomeworkSpeechResultDTO();
        response.setSentence(toSentenceResult(result));
        List<HomeworkLessonEntity> lessons = homeworkTaskSupport.lessons(homeworkId);
        response.setTask(homeworkTaskSupport.task(homework, lessons, userId, taskType));
        return response;
    }

    @Override
    public HomeworkTaskSubmitResultDTO submitTask(Long userId, Long homeworkId, Integer taskType) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        int type = taskType == null ? 0 : taskType;
        if (type != HomeworkTaskSupport.TASK_READ && type != HomeworkTaskSupport.TASK_RECITE) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        List<HomeworkLessonEntity> lessons = homeworkTaskSupport.lessons(homeworkId);
        HomeworkTaskDTO task = homeworkTaskSupport.task(homework, lessons, userId, type);
        int missing = task.getTotalSentences() - task.getAttemptedSentences();
        if (missing > 0) {
            String action = type == HomeworkTaskSupport.TASK_READ ? "朗读" : "背诵";
            throw new BusinessException(HomeworkErrorCode.TASK_NOT_COMPLETED.getCode(),
                    "还有 " + missing + " 句未完成，请先" + action);
        }
        HomeworkTaskStatusEntity status = homeworkTaskStatusDb.query(homeworkId, userId, type);
        if (status == null) {
            status = new HomeworkTaskStatusEntity();
            status.setHomeworkId(homeworkId);
            status.setUserId(userId);
            status.setTaskType(type);
            status.setStatus(2);
            status.setSubmittedVersion(homework.getLessonVersion());
            status.setSubmittedAt(LocalDateTime.now());
            homeworkTaskStatusDb.add(status);
        }
        else {
            status.setStatus(2);
            status.setSubmittedVersion(homework.getLessonVersion());
            status.setSubmittedAt(LocalDateTime.now());
            homeworkTaskStatusDb.update(status);
        }
        HomeworkTaskSubmitResultDTO result = new HomeworkTaskSubmitResultDTO();
        result.setTask(homeworkTaskSupport.task(homework, lessons, userId, type));
        return result;
    }

    @Override
    public HomeworkTaskResultsDTO taskResults(Long userId, Long homeworkId, Integer taskType) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        int type = taskType == null ? 0 : taskType;
        if (type != HomeworkTaskSupport.TASK_READ && type != HomeworkTaskSupport.TASK_RECITE) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        return homeworkTaskSupport.taskResults(homework, homeworkTaskSupport.lessons(homeworkId), userId, type);
    }

    @Override
    public HomeworkWritingDTO writing(Long userId, Long homeworkId) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        return homeworkTaskSupport.writing(homework, userId);
    }

    @Override
    public HomeworkWritingDTO uploadWritingPhoto(Long userId, Long homeworkId, Path sourceFile, String fileName,
                                                 String contentType, long size) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        String normalizedType = validatePhoto(fileName, contentType, size);
        HomeworkWritingEntity existing = homeworkWritingDb.query(homeworkId, userId);
        if (existing != null && homeworkWritingPhotoDb.queryByWriting(existing.getId()).size() >= PHOTO_LIMIT) {
            throw new BusinessException(HomeworkErrorCode.WRITING_PHOTO_INVALID.getCode(), "最多上传 6 张照片");
        }
        String fileId;
        try (InputStream input = Files.newInputStream(sourceFile)) {
            fileId = fileCoreService.upload(input);
        }
        catch (IOException | RuntimeException e) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
        try {
            return transactionTemplate.execute(status -> {
                HomeworkWritingEntity writing = homeworkWritingDb.query(homeworkId, userId);
                if (writing == null) {
                    writing = new HomeworkWritingEntity();
                    writing.setHomeworkId(homeworkId);
                    writing.setUserId(userId);
                    writing.setStatus(HomeworkTaskSupport.WRITING_NONE);
                    homeworkWritingDb.add(writing);
                }
                else {
                    clearGradeIfNeeded(writing);
                }
                int sort = homeworkWritingPhotoDb.queryByWriting(writing.getId()).size() + 1;
                HomeworkWritingPhotoEntity photo = new HomeworkWritingPhotoEntity();
                photo.setWritingId(writing.getId());
                photo.setFileId(fileId);
                photo.setFileName(fileName == null ? "photo" : fileName);
                photo.setContentType(normalizedType);
                photo.setSize(size);
                photo.setSort(sort);
                homeworkWritingPhotoDb.add(photo);
                return homeworkTaskSupport.writing(homework, userId);
            });
        }
        catch (RuntimeException e) {
            deleteFileQuietly(fileId);
            throw e;
        }
    }

    @Override
    public HomeworkWritingDTO deleteWritingPhoto(Long userId, Long homeworkId, Long photoId) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        HomeworkWritingEntity writing = homeworkWritingDb.query(homeworkId, userId);
        HomeworkWritingPhotoEntity photo = photoId == null ? null : homeworkWritingPhotoDb.queryById(photoId);
        if (writing == null || photo == null || !writing.getId().equals(photo.getWritingId())) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
        HomeworkWritingDTO result = transactionTemplate.execute(status -> {
            homeworkWritingPhotoDb.remove(photo.getId());
            HomeworkWritingEntity latest = homeworkWritingDb.query(homeworkId, userId);
            if (latest != null) {
                clearGradeIfNeeded(latest);
            }
            return homeworkTaskSupport.writing(homework, userId);
        });
        deleteFileQuietly(photo.getFileId());
        return result;
    }

    @Override
    public HomeworkWritingDTO submitWriting(Long userId, Long homeworkId) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        HomeworkWritingEntity writing = homeworkWritingDb.query(homeworkId, userId);
        if (writing == null || homeworkWritingPhotoDb.queryByWriting(writing.getId()).isEmpty()) {
            throw new BusinessException(HomeworkErrorCode.WRITING_PHOTO_INVALID.getCode(),
                    "请至少上传一张书写照片");
        }
        writing.setStatus(HomeworkTaskSupport.WRITING_PENDING);
        writing.setSubmittedAt(LocalDateTime.now());
        writing.setGradedAt(null);
        writing.setGradedBy(null);
        homeworkWritingDb.update(writing);
        return homeworkTaskSupport.writing(homework, userId);
    }

    @Override
    public HomeworkFileStreamDTO openWritingPhoto(Long userId, Long homeworkId, Long photoId) {
        HomeworkEntity homework = homeworkAccessSupport.requireHomework(homeworkId);
        homeworkAccessSupport.requireVisibleMember(homework, userId);
        HomeworkWritingEntity writing = homeworkWritingDb.query(homeworkId, userId);
        HomeworkWritingPhotoEntity photo = photoId == null ? null : homeworkWritingPhotoDb.queryById(photoId);
        if (writing == null || photo == null || !writing.getId().equals(photo.getWritingId())) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
        return openPhotoStream(photo);
    }

    private HomeworkSummaryDTO summary(HomeworkEntity homework, Long classId, Long userId) {
        List<HomeworkLessonEntity> lessons = homeworkTaskSupport.lessons(homework.getId());
        HomeworkSummaryDTO summary = new HomeworkSummaryDTO();
        summary.setId(homework.getId());
        summary.setClassId(classId);
        summary.setTitle(homework.getTitle());
        summary.setDueAt(homework.getDueAt());
        summary.setPublishedAt(homework.getPublishedAt());
        HomeworkListenTaskDTO listen = homeworkTaskSupport.listenTask(homework, lessons, userId);
        summary.setHasListen(!listen.getLessons().isEmpty());
        summary.setListenStatus(listen.getStatus());
        HomeworkTaskDTO read = homeworkTaskSupport.task(homework, lessons, userId, HomeworkTaskSupport.TASK_READ);
        HomeworkTaskDTO recite = homeworkTaskSupport.task(homework, lessons, userId,
                HomeworkTaskSupport.TASK_RECITE);
        summary.setReadStatus(read.getStatus());
        summary.setReadAttempted(read.getAttemptedSentences());
        summary.setReadTotal(read.getTotalSentences());
        summary.setReciteStatus(recite.getStatus());
        summary.setReciteAttempted(recite.getAttemptedSentences());
        summary.setReciteTotal(recite.getTotalSentences());
        summary.setWriteStatus(homeworkTaskSupport.writing(homework, userId).getStatus());
        return summary;
    }

    private void syncListenTaskStatus(Long homeworkId, Long userId, HomeworkListenTaskDTO task) {
        HomeworkTaskStatusEntity status = homeworkTaskStatusDb.query(homeworkId, userId,
                HomeworkTaskSupport.TASK_LISTEN);
        if (status == null) {
            status = new HomeworkTaskStatusEntity();
            status.setHomeworkId(homeworkId);
            status.setUserId(userId);
            status.setTaskType(HomeworkTaskSupport.TASK_LISTEN);
            status.setStatus(task.getStatus());
            if (task.getStatus() == 2) {
                status.setSubmittedAt(LocalDateTime.now());
            }
            homeworkTaskStatusDb.add(status);
            return;
        }
        int current = status.getStatus() == null ? 0 : status.getStatus();
        int next = Math.max(current, task.getStatus() == null ? 0 : task.getStatus());
        if (next != current) {
            status.setStatus(next);
            if (next == 2 && status.getSubmittedAt() == null) {
                status.setSubmittedAt(LocalDateTime.now());
            }
            homeworkTaskStatusDb.update(status);
        }
    }

    /**
     * 评测后同步任务状态：已提交当前版本保持已提交，否则置为进行中。
     */
    private void touchTaskStatus(HomeworkEntity homework, Long userId, int taskType) {
        HomeworkTaskStatusEntity status = homeworkTaskStatusDb.query(homework.getId(), userId, taskType);
        if (status == null) {
            status = new HomeworkTaskStatusEntity();
            status.setHomeworkId(homework.getId());
            status.setUserId(userId);
            status.setTaskType(taskType);
            status.setStatus(1);
            homeworkTaskStatusDb.add(status);
            return;
        }
        boolean submittedCurrent = status.getStatus() != null && status.getStatus() == 2
                && homework.getLessonVersion().equals(status.getSubmittedVersion());
        if (!submittedCurrent && (status.getStatus() == null || status.getStatus() != 1)) {
            status.setStatus(1);
            homeworkTaskStatusDb.update(status);
        }
    }

    private SentenceResultDTO toSentenceResult(HomeworkSentenceResultEntity entity) {
        return homeworkTaskSupport.toSentenceResult(entity);
    }

    private void clearGradeIfNeeded(HomeworkWritingEntity writing) {
        if (writing.getStatus() != null && (writing.getStatus() == HomeworkTaskSupport.WRITING_PASSED
                || writing.getStatus() == HomeworkTaskSupport.WRITING_REJECTED)) {
            writing.setStatus(writing.getSubmittedAt() == null
                    ? HomeworkTaskSupport.WRITING_NONE : HomeworkTaskSupport.WRITING_PENDING);
            writing.setGradedAt(null);
            writing.setGradedBy(null);
            homeworkWritingDb.update(writing);
        }
    }

    private ClassMemberEntity requireJoinedMember(Long classId, Long userId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        ClassMemberEntity member = clazz == null || userId == null ? null
                : classMemberDb.queryByClassAndUser(classId, userId);
        if (member == null || member.getJoined() == null || member.getJoined() != 1) {
            throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
        }
        return member;
    }

    private String validatePhoto(String fileName, String contentType, long size) {
        String extension = extensionOf(fileName);
        if (size <= 0 || size > PHOTO_MAX_SIZE || !PHOTO_EXTENSIONS.contains(extension)) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
        String type = contentType == null ? "" : contentType.trim().toLowerCase(Locale.ROOT);
        if (type.isEmpty() || "application/octet-stream".equals(type)) {
            type = "png".equals(extension) ? "image/png" : "image/jpeg";
        }
        if (!PHOTO_CONTENT_TYPES.contains(type)) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
        return type;
    }

    private HomeworkFileStreamDTO openPhotoStream(HomeworkWritingPhotoEntity photo) {
        if (!fileCoreService.exists(photo.getFileId())) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
        try {
            return new HomeworkFileStreamDTO(fileCoreService.openInputStream(photo.getFileId()),
                    photo.getSize() == null ? 0 : photo.getSize(), photo.getContentType(), photo.getFileName());
        }
        catch (RuntimeException e) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
    }

    private void deleteFileQuietly(String fileId) {
        if (fileId == null || fileId.isBlank()) {
            return;
        }
        try {
            fileCoreService.delete(fileId);
        }
        catch (RuntimeException e) {
            log.warn("删除书写照片文件失败，fileId={}", fileId, e);
        }
    }

    private static String contentType(HomeworkLessonEntity snapshot) {
        if (snapshot.getAudioContentType() != null && !snapshot.getAudioContentType().isBlank()) {
            return snapshot.getAudioContentType();
        }
        String extension = extensionOf(snapshot.getAudioFileName());
        if ("mp3".equals(extension) || "m4a".equals(extension)) {
            return "audio/mpeg";
        }
        return "application/octet-stream";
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

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
