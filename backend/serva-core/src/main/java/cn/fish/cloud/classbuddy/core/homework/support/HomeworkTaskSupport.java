package cn.fish.cloud.classbuddy.core.homework.support;

import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.entity.SignedLinkDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkListenTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSentenceDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskResultsDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.LessonTaskResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ListenLessonStateDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SentenceResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.WritingPhotoDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordStatusDTO;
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
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 作业任务状态与结果组装：听/读/背进度、逐句结果与书写状态。
 */
@Component
@RequiredArgsConstructor
public class HomeworkTaskSupport {

    /** 听任务类型 */
    public static final int TASK_LISTEN = 1;

    /** 读任务类型 */
    public static final int TASK_READ = 2;

    /** 背任务类型 */
    public static final int TASK_RECITE = 3;

    /** 写状态：未提交 */
    public static final int WRITING_NONE = 0;

    /** 写状态：待批改 */
    public static final int WRITING_PENDING = 1;

    /** 写状态：已通过 */
    public static final int WRITING_PASSED = 2;

    /** 写状态：未通过 */
    public static final int WRITING_REJECTED = 3;

    /**
     * 听力完成阈值：距结尾不超过 1 秒；音频不足 1 秒时需全部听完。
     */
    private static final int LISTEN_TAIL_TOLERANCE_MS = 1000;

    private final HomeworkLessonDb homeworkLessonDb;

    private final HomeworkTaskStatusDb homeworkTaskStatusDb;

    private final HomeworkListenProgressDb homeworkListenProgressDb;

    private final HomeworkSentenceResultDb homeworkSentenceResultDb;

    private final HomeworkWritingDb homeworkWritingDb;

    private final HomeworkWritingPhotoDb homeworkWritingPhotoDb;

    private final FileCoreService fileCoreService;

    /**
     * 查询作业当前课文快照。
     *
     * @param homeworkId 作业 id
     * @return 快照列表
     */
    public List<HomeworkLessonEntity> lessons(Long homeworkId) {
        return homeworkLessonDb.queryByHomework(homeworkId);
    }

    /**
     * 查询需要听音频的课文快照。
     *
     * @param lessons 快照列表
     * @return 有音频的快照
     */
    public List<HomeworkLessonEntity> audioLessons(List<HomeworkLessonEntity> lessons) {
        return lessons.stream()
                .filter(lesson -> lesson.getAudioReady() != null && lesson.getAudioReady() == 1)
                .toList();
    }

    /**
     * 统计全部快照句子数。
     *
     * @param lessons 快照列表
     * @return 句子总数
     */
    public int totalSentences(List<HomeworkLessonEntity> lessons) {
        int total = 0;
        for (HomeworkLessonEntity lesson : lessons) {
            total += HomeworkSnapshotSupport.parse(lesson.getSentenceSnapshot()).size();
        }
        return total;
    }

    /**
     * 组装读/背任务状态。
     *
     * @param homework 作业
     * @param lessons  当前快照
     * @param userId   学生用户 id
     * @param taskType 任务类型
     * @return 任务状态
     */
    public HomeworkTaskDTO task(HomeworkEntity homework, List<HomeworkLessonEntity> lessons, Long userId,
                                int taskType) {
        HomeworkTaskDTO task = new HomeworkTaskDTO();
        task.setTaskType(taskType);
        task.setTotalSentences(totalSentences(lessons));
        Set<String> activeKeys = activeSentenceKeys(lessons);
        Set<String> attemptedKeys = new HashSet<>();
        for (HomeworkSentenceResultEntity result
                : homeworkSentenceResultDb.queryByHomeworkUserTask(homework.getId(), userId, taskType)) {
            String key = result.getHomeworkLessonId() + ":" + result.getSeq();
            if (activeKeys.contains(key)) {
                attemptedKeys.add(key);
            }
        }
        task.setAttemptedSentences(attemptedKeys.size());
        HomeworkTaskStatusEntity status = homeworkTaskStatusDb.query(homework.getId(), userId, taskType);
        int effective = status == null || status.getStatus() == null ? 0 : status.getStatus();
        if (effective == 2 && !homework.getLessonVersion().equals(status.getSubmittedVersion())) {
            effective = attemptedKeys.isEmpty() ? 0 : 1;
        }
        if (effective == 0 && !attemptedKeys.isEmpty()) {
            effective = 1;
        }
        task.setStatus(effective);
        task.setSubmittedVersion(status == null ? null : status.getSubmittedVersion());
        task.setSubmittedAt(status == null ? null : status.getSubmittedAt());
        return task;
    }

    /**
     * 组装听任务状态与各篇课文进度。
     *
     * @param homework 作业
     * @param lessons  当前快照
     * @param userId   学生用户 id
     * @return 听任务状态
     */
    public HomeworkListenTaskDTO listenTask(HomeworkEntity homework, List<HomeworkLessonEntity> lessons,
                                            Long userId) {
        HomeworkListenTaskDTO task = new HomeworkListenTaskDTO();
        List<HomeworkLessonEntity> audioLessons = audioLessons(lessons);
        Map<Long, HomeworkListenProgressEntity> progressMap = new HashMap<>();
        for (HomeworkListenProgressEntity progress
                : homeworkListenProgressDb.queryByHomeworkAndUser(homework.getId(), userId)) {
            progressMap.put(progress.getHomeworkLessonId(), progress);
        }
        boolean allCompleted = !audioLessons.isEmpty();
        boolean anyProgress = false;
        for (HomeworkLessonEntity lesson : audioLessons) {
            HomeworkListenProgressEntity progress = progressMap.get(lesson.getId());
            ListenLessonStateDTO state = new ListenLessonStateDTO();
            state.setLessonSnapshotId(lesson.getId());
            state.setTitle(lesson.getLessonTitle());
            state.setListenedMs(progress == null || progress.getListenedMs() == null ? 0 : progress.getListenedMs());
            state.setCompleted(progress != null && progress.getCompleted() != null && progress.getCompleted() == 1);
            if (state.getListenedMs() > 0) {
                anyProgress = true;
            }
            if (!state.isCompleted()) {
                allCompleted = false;
            }
            task.getLessons().add(state);
        }
        int status = audioLessons.isEmpty() ? 0 : allCompleted ? 2 : anyProgress ? 1 : 0;
        task.setStatus(status);
        return task;
    }

    /**
     * 组装读/背任务逐句结果。
     *
     * @param homework 作业
     * @param lessons  当前快照
     * @param userId   学生用户 id
     * @param taskType 任务类型
     * @return 逐句结果
     */
    public HomeworkTaskResultsDTO taskResults(HomeworkEntity homework, List<HomeworkLessonEntity> lessons,
                                              Long userId, int taskType) {
        HomeworkTaskResultsDTO results = new HomeworkTaskResultsDTO();
        results.setTaskType(taskType);
        results.setTask(task(homework, lessons, userId, taskType));
        Set<String> activeKeys = activeSentenceKeys(lessons);
        Map<String, HomeworkSentenceResultEntity> resultMap = new HashMap<>();
        for (HomeworkSentenceResultEntity result
                : homeworkSentenceResultDb.queryByHomeworkUserTask(homework.getId(), userId, taskType)) {
            String key = result.getHomeworkLessonId() + ":" + result.getSeq();
            if (activeKeys.contains(key)) {
                resultMap.put(key, result);
            }
        }
        for (HomeworkLessonEntity lesson : lessons) {
            LessonTaskResultDTO lessonResult = new LessonTaskResultDTO();
            lessonResult.setLessonSnapshotId(lesson.getId());
            lessonResult.setTitle(lesson.getLessonTitle());
            for (HomeworkSentenceDTO sentence : HomeworkSnapshotSupport.parse(lesson.getSentenceSnapshot())) {
                HomeworkSentenceResultEntity entity = resultMap.get(lesson.getId() + ":" + sentence.getSeq());
                if (entity == null) {
                    continue;
                }
                lessonResult.getSentences().add(toSentenceResult(entity));
            }
            results.getLessons().add(lessonResult);
        }
        return results;
    }

    /**
     * 组装书写任务状态与照片。
     *
     * @param homework 作业
     * @param userId   学生用户 id
     * @return 书写任务
     */
    public HomeworkWritingDTO writing(HomeworkEntity homework, Long userId) {
        HomeworkWritingDTO dto = new HomeworkWritingDTO();
        HomeworkWritingEntity writing = homeworkWritingDb.query(homework.getId(), userId);
        if (writing == null) {
            dto.setStatus(WRITING_NONE);
            return dto;
        }
        dto.setStatus(writing.getStatus() == null ? WRITING_NONE : writing.getStatus());
        dto.setSubmittedAt(writing.getSubmittedAt());
        dto.setGradedAt(writing.getGradedAt());
        for (HomeworkWritingPhotoEntity photo : homeworkWritingPhotoDb.queryByWriting(writing.getId())) {
            WritingPhotoDTO photoDto = toPhoto(photo);
            SignedLinkDTO link = fileCoreService.signDownload(photo.getFileId(), photo.getContentType());
            photoDto.setUrl(link.url());
            photoDto.setExpiresAt(link.expiresAt());
            dto.getPhotos().add(photoDto);
        }
        return dto;
    }

    /**
     * 逐句结果实体转业务对象。
     *
     * @param entity 结果实体
     * @return 逐句结果
     */
    public SentenceResultDTO toSentenceResult(HomeworkSentenceResultEntity entity) {
        SentenceResultDTO dto = new SentenceResultDTO();
        dto.setSeq(entity.getSeq());
        dto.setText(entity.getTextSnapshot());
        List<SpeechWordStatusDTO> lastWords = parseWords(entity.getLastWords());
        dto.setWords(lastWords);
        dto.setProblemWords(problemsFromWords(lastWords));
        dto.setBestWords(parseWords(entity.getBestWords()));
        dto.setBestProblemWords(parseProblems(entity.getBestProblemWords()));
        dto.setBestProblemCount(entity.getBestProblemCount());
        dto.setAttempts(entity.getAttempts());
        dto.setLastAttemptAt(entity.getLastAttemptAt());
        return dto;
    }

    /**
     * 照片实体转业务对象。
     *
     * @param entity 照片实体
     * @return 照片业务对象
     */
    public WritingPhotoDTO toPhoto(HomeworkWritingPhotoEntity entity) {
        WritingPhotoDTO dto = new WritingPhotoDTO();
        dto.setId(entity.getId());
        dto.setFileName(entity.getFileName());
        dto.setContentType(entity.getContentType());
        dto.setSize(entity.getSize());
        dto.setSort(entity.getSort());
        return dto;
    }

    /**
     * 解析逐词 JSON。
     *
     * @param json JSON 文本
     * @return 逐词状态
     */
    public static List<SpeechWordStatusDTO> parseWords(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<SpeechWordStatusDTO> words = JSON.parseArray(json, SpeechWordStatusDTO.class);
            return words == null ? new ArrayList<>() : new ArrayList<>(words);
        }
        catch (RuntimeException e) {
            return new ArrayList<>();
        }
    }

    /**
     * 解析问题词 JSON。
     *
     * @param json JSON 文本
     * @return 问题词
     */
    public static List<SpeechErrorWordDTO> parseProblems(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<SpeechErrorWordDTO> words = JSON.parseArray(json, SpeechErrorWordDTO.class);
            return words == null ? new ArrayList<>() : new ArrayList<>(words);
        }
        catch (RuntimeException e) {
            return new ArrayList<>();
        }
    }

    /**
     * 从逐词状态提取问题词并去重。
     *
     * @param words 逐词状态
     * @return 问题词
     */
    public static List<SpeechErrorWordDTO> problemsFromWords(List<SpeechWordStatusDTO> words) {
        List<SpeechErrorWordDTO> problems = new ArrayList<>();
        if (words == null) {
            return problems;
        }
        for (SpeechWordStatusDTO word : words) {
            if (word == null || "CORRECT".equals(word.getStatus())) {
                continue;
            }
            boolean exists = problems.stream().anyMatch(problem -> problem.getWord().equals(word.getWord())
                    && problem.getType().equals(word.getStatus()));
            if (!exists) {
                problems.add(new SpeechErrorWordDTO(word.getWord(), word.getStatus()));
            }
        }
        return problems;
    }

    private Set<String> activeSentenceKeys(List<HomeworkLessonEntity> lessons) {
        Set<String> keys = new HashSet<>();
        for (HomeworkLessonEntity lesson : lessons) {
            for (HomeworkSentenceDTO sentence : HomeworkSnapshotSupport.parse(lesson.getSentenceSnapshot())) {
                keys.add(lesson.getId() + ":" + sentence.getSeq());
            }
        }
        return keys;
    }

    /**
     * 判断一次上报进度是否达到听完阈值。
     *
     * @param listenedMs 已听位置
     * @param durationMs 音频时长
     * @return 是否听完
     */
    public static boolean isListenCompleted(int listenedMs, Integer durationMs) {
        if (durationMs == null || durationMs <= 0) {
            return false;
        }
        if (durationMs < LISTEN_TAIL_TOLERANCE_MS) {
            return listenedMs >= durationMs;
        }
        return listenedMs >= durationMs - LISTEN_TAIL_TOLERANCE_MS;
    }
}
