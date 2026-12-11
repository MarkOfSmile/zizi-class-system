package cn.fish.cloud.classbuddy.core.summary.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.SummaryErrorCode;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkListenTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSentenceDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskResultsDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.LessonTaskResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SentenceResultDTO;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkSnapshotSupport;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkTaskSupport;
import cn.fish.cloud.classbuddy.core.summary.WeeklySummaryGenerateCoreService;
import cn.fish.cloud.classbuddy.core.summary.config.WeeklySummaryProperties;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryCorrectionDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryDetailSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryHomeworkSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryLessonSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryRowDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryTaskSnapshotDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkLessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkTaskStatusDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkLessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkTaskStatusEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryRowDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryRowEntity;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 周汇总生成核心服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeeklySummaryGenerateCoreServiceImpl implements WeeklySummaryGenerateCoreService {

    /** 状态：× */
    private static final int STATUS_FAILED = 0;

    /** 状态：✓ */
    private static final int STATUS_PASSED = 1;

    /** 状态：— */
    private static final int STATUS_NONE = 2;

    private static final String FLAG_LISTEN_UNFINISHED = "LISTEN_UNFINISHED";

    private static final String FLAG_UNFINISHED = "UNFINISHED";

    private static final String FLAG_NOT_JOINED = "NOT_JOINED";

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final HomeworkClassDb homeworkClassDb;

    private final HomeworkDb homeworkDb;

    private final HomeworkLessonDb homeworkLessonDb;

    private final HomeworkTaskStatusDb homeworkTaskStatusDb;

    private final HomeworkTaskSupport homeworkTaskSupport;

    private final WeeklySummaryDb weeklySummaryDb;

    private final WeeklySummaryRowDb weeklySummaryRowDb;

    private final WeeklySummaryProperties properties;

    private final Clock summaryClock;

    private final TransactionTemplate transactionTemplate;

    @Override
    public int generateWeek(LocalDate weekStart, boolean finalize, Long classId) {
        validateWeekStart(weekStart);
        List<ClassEntity> classes;
        if (classId != null) {
            ClassEntity clazz = classDb.queryById(classId);
            if (clazz == null) {
                throw SummaryErrorCode.SUMMARY_NOT_FOUND.toException();
            }
            classes = List.of(clazz);
        }
        else {
            classes = classDb.queryAllActive();
        }
        int count = 0;
        for (ClassEntity clazz : classes) {
            try {
                if (generateClass(clazz, weekStart, finalize)) {
                    count++;
                }
            }
            catch (RuntimeException e) {
                log.error("生成班级周汇总失败，classId={}, weekStart={}", clazz.getId(), weekStart, e);
                throw SummaryErrorCode.GENERATE_FAILED.toException();
            }
        }
        return count;
    }

    @Override
    public int runScheduled(LocalDate today) {
        DayOfWeek dayOfWeek = today.getDayOfWeek();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        if (dayOfWeek == DayOfWeek.MONDAY) {
            return generateWeek(weekStart, true, null);
        }
        if (dayOfWeek == DayOfWeek.WEDNESDAY || dayOfWeek == DayOfWeek.THURSDAY
                || dayOfWeek == DayOfWeek.FRIDAY || dayOfWeek == DayOfWeek.SATURDAY
                || dayOfWeek == DayOfWeek.SUNDAY) {
            return generateWeek(weekStart, false, null);
        }
        return 0;
    }

    @Override
    public int trigger(LocalDate weekStart, Boolean finalize, Long classId) {
        if (!properties.isTestTriggerEnabled()) {
            throw new BusinessException(SummaryErrorCode.GENERATE_FAILED.getCode(), "周汇总测试触发未开启");
        }
        LocalDate target = weekStart == null
                ? LocalDate.now(summaryClock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1)
                : weekStart;
        return generateWeek(target, Boolean.TRUE.equals(finalize), classId);
    }

    private void validateWeekStart(LocalDate weekStart) {
        if (weekStart == null || weekStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw SummaryErrorCode.WEEK_INVALID.toException();
        }
        LocalDate currentWeekStart = LocalDate.now(summaryClock)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (!weekStart.isBefore(currentWeekStart)) {
            throw SummaryErrorCode.WEEK_INVALID.toException();
        }
    }

    /**
     * 生成单个班级的周汇总；无作业或已定稿时跳过。
     */
    private boolean generateClass(ClassEntity clazz, LocalDate weekStart, boolean finalize) {
        List<HomeworkEntity> homeworks = weekHomeworks(clazz.getId(), weekStart);
        if (homeworks.isEmpty()) {
            return false;
        }
        WeeklySummaryEntity existing = weeklySummaryDb.queryByClassAndWeek(clazz.getId(), weekStart);
        if (existing != null && existing.getStatus() != null && existing.getStatus() == 1) {
            return false;
        }
        Map<Long, List<HomeworkLessonEntity>> lessonsMap = new HashMap<>();
        for (HomeworkEntity homework : homeworks) {
            lessonsMap.put(homework.getId(), homeworkLessonDb.queryByHomework(homework.getId()));
        }
        List<String> lessonNames = collectLessonNames(homeworks, lessonsMap);
        List<ClassMemberEntity> members = classMemberDb.queryByClass(clazz.getId());
        WeeklySummaryEntity summary = transactionTemplate.execute(status -> {
            WeeklySummaryEntity target = existing;
            if (target == null) {
                target = new WeeklySummaryEntity();
                target.setClassId(clazz.getId());
                target.setWeekStart(weekStart);
                target.setWeekEnd(weekStart.plusDays(6));
                target.setStatus(finalize ? 1 : 0);
                target.setLessonNames(JSON.toJSONString(lessonNames));
                target.setGeneratedAt(LocalDateTime.now(summaryClock));
                if (finalize) {
                    target.setFinalizedAt(LocalDateTime.now(summaryClock));
                }
                weeklySummaryDb.add(target);
            }
            else {
                target.setLessonNames(JSON.toJSONString(lessonNames));
                target.setStatus(finalize ? 1 : 0);
                if (finalize) {
                    target.setFinalizedAt(LocalDateTime.now(summaryClock));
                }
                weeklySummaryDb.update(target);
            }
            weeklySummaryRowDb.removeBySummary(target.getId());
            int sortOrder = 1;
            for (ClassMemberEntity member : members) {
                RowComputation computation = computeRow(homeworks, lessonsMap, member);
                WeeklySummaryRowEntity row = new WeeklySummaryRowEntity();
                row.setSummaryId(target.getId());
                row.setMemberId(member.getId());
                row.setDisplayName(member.getDisplayName());
                row.setNameSort(member.getNameSort());
                row.setListenStatus(computation.row().getListenStatus());
                row.setReadStatus(computation.row().getReadStatus());
                row.setReciteStatus(computation.row().getReciteStatus());
                row.setCorrections(computation.row().getCorrections().isEmpty() ? null
                        : JSON.toJSONString(computation.row().getCorrections()));
                row.setDetailSnapshot(JSON.toJSONString(computation.snapshot()));
                row.setSortOrder(sortOrder++);
                weeklySummaryRowDb.add(row);
            }
            return target;
        });
        return summary != null;
    }

    private List<String> collectLessonNames(List<HomeworkEntity> homeworks,
                                            Map<Long, List<HomeworkLessonEntity>> lessonsMap) {
        Set<String> names = new LinkedHashSet<>();
        for (HomeworkEntity homework : homeworks) {
            for (HomeworkLessonEntity lesson : lessonsMap.getOrDefault(homework.getId(), List.of())) {
                names.add(lesson.getLessonTitle());
            }
        }
        return new ArrayList<>(names);
    }

    private RowComputation computeRow(List<HomeworkEntity> homeworks,
                                      Map<Long, List<HomeworkLessonEntity>> lessonsMap,
                                      ClassMemberEntity member) {
        List<HomeworkEntity> applicable = new ArrayList<>();
        for (HomeworkEntity homework : homeworks) {
            if (member.getJoined() != null && member.getJoined() == 1 && member.getJoinedAt() != null
                    && homework.getPublishedAt().isBefore(member.getJoinedAt())) {
                continue;
            }
            applicable.add(homework);
        }
        SummaryRowDTO row = new SummaryRowDTO();
        row.setMemberId(member.getId());
        row.setDisplayName(member.getDisplayName());
        row.setSortOrder(0);
        SummaryDetailSnapshotDTO snapshot = new SummaryDetailSnapshotDTO();
        if (applicable.isEmpty()) {
            row.setListenStatus(STATUS_NONE);
            row.setReadStatus(STATUS_NONE);
            row.setReciteStatus(STATUS_NONE);
            return new RowComputation(row, snapshot);
        }
        boolean joined = member.getJoined() != null && member.getJoined() == 1 && member.getUserId() != null;
        if (!joined) {
            boolean hasAudio = applicable.stream()
                    .anyMatch(homework -> !homeworkTaskSupport.audioLessons(
                            lessonsMap.getOrDefault(homework.getId(), List.of())).isEmpty());
            row.setListenStatus(hasAudio ? STATUS_FAILED : STATUS_NONE);
            row.setReadStatus(STATUS_FAILED);
            row.setReciteStatus(STATUS_FAILED);
            row.setCorrections(new ArrayList<>(List.of(SummaryCorrectionDTO.flag(FLAG_NOT_JOINED))));
            for (HomeworkEntity homework : applicable) {
                snapshot.getHomeworks().add(placeholderHomeworkSnapshot(homework,
                        lessonsMap.getOrDefault(homework.getId(), List.of())));
            }
            return new RowComputation(row, snapshot);
        }
        boolean listenUnfinished = false;
        boolean listenHasContent = false;
        boolean readFailed = false;
        boolean reciteFailed = false;
        boolean unfinished = false;
        List<SummaryCorrectionDTO> wordCorrections = new ArrayList<>();
        Set<String> seenWords = new HashSet<>();
        for (HomeworkEntity homework : applicable) {
            List<HomeworkLessonEntity> lessons = lessonsMap.getOrDefault(homework.getId(), List.of());
            HomeworkListenTaskDTO listen = homeworkTaskSupport.listenTask(homework, lessons, member.getUserId());
            if (!listen.getLessons().isEmpty()) {
                listenHasContent = true;
            }
            if (!listen.getLessons().isEmpty() && listen.getStatus() != 2) {
                listenUnfinished = true;
            }
            HomeworkTaskResultsDTO read = homeworkTaskSupport.taskResults(homework, lessons, member.getUserId(),
                    HomeworkTaskSupport.TASK_READ);
            HomeworkTaskResultsDTO recite = homeworkTaskSupport.taskResults(homework, lessons, member.getUserId(),
                    HomeworkTaskSupport.TASK_RECITE);
            TaskCheck readCheck = checkTask(homework, lessons, read, FLAG_UNFINISHED);
            TaskCheck reciteCheck = checkTask(homework, lessons, recite, FLAG_UNFINISHED);
            if (!readCheck.completed()) {
                readFailed = true;
            }
            if (!reciteCheck.completed()) {
                reciteFailed = true;
            }
            if (readCheck.unfinished() || reciteCheck.unfinished()) {
                unfinished = true;
            }
            for (SummaryCorrectionDTO correction : readCheck.words()) {
                addWord(wordCorrections, seenWords, correction);
            }
            for (SummaryCorrectionDTO correction : reciteCheck.words()) {
                addWord(wordCorrections, seenWords, correction);
            }
            snapshot.getHomeworks().add(toHomeworkSnapshot(homework, lessons, listen, read, recite));
        }
        row.setListenStatus(!listenHasContent ? STATUS_NONE : listenUnfinished ? STATUS_FAILED : STATUS_PASSED);
        row.setReadStatus(readFailed ? STATUS_FAILED : STATUS_PASSED);
        row.setReciteStatus(reciteFailed ? STATUS_FAILED : STATUS_PASSED);
        List<SummaryCorrectionDTO> corrections = new ArrayList<>();
        if (row.getListenStatus() == STATUS_FAILED) {
            corrections.add(SummaryCorrectionDTO.flag(FLAG_LISTEN_UNFINISHED));
        }
        corrections.addAll(wordCorrections);
        if (unfinished) {
            corrections.add(SummaryCorrectionDTO.flag(FLAG_UNFINISHED));
        }
        row.setCorrections(corrections);
        return new RowComputation(row, snapshot);
    }

    /**
     * 检查一项读/背任务是否完成、是否有缺句与问题词。
     */
    private TaskCheck checkTask(HomeworkEntity homework, List<HomeworkLessonEntity> lessons,
                                HomeworkTaskResultsDTO results, String unfinishedFlag) {
        boolean submitted = results.getTask() != null && results.getTask().getStatus() != null
                && results.getTask().getStatus() == 2;
        Map<String, SentenceResultDTO> resultMap = new HashMap<>();
        for (LessonTaskResultDTO lesson : results.getLessons()) {
            for (SentenceResultDTO sentence : lesson.getSentences()) {
                resultMap.put(lesson.getLessonSnapshotId() + ":" + sentence.getSeq(), sentence);
            }
        }
        boolean unfinished = !submitted;
        boolean hasProblem = false;
        List<SummaryCorrectionDTO> words = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (HomeworkLessonEntity lesson : lessons) {
            for (HomeworkSentenceDTO sentence : HomeworkSnapshotSupport.parse(lesson.getSentenceSnapshot())) {
                SentenceResultDTO result = resultMap.get(lesson.getId() + ":" + sentence.getSeq());
                if (result == null || result.getAttempts() == null || result.getAttempts() == 0) {
                    unfinished = true;
                    continue;
                }
                int problems = result.getBestProblemCount() == null ? 0 : result.getBestProblemCount();
                if (problems > 0) {
                    hasProblem = true;
                    for (var problem : result.getBestProblemWords()) {
                        if (problem == null || problem.getWord() == null) {
                            continue;
                        }
                        String key = problem.getWord() + "|" + problem.getType();
                        if (seen.add(key)) {
                            words.add(SummaryCorrectionDTO.word(problem.getWord(), problem.getType()));
                        }
                    }
                }
            }
        }
        return new TaskCheck(submitted && !unfinished && !hasProblem, unfinished, words);
    }

    private SummaryHomeworkSnapshotDTO toHomeworkSnapshot(HomeworkEntity homework,
                                                          List<HomeworkLessonEntity> lessons,
                                                          HomeworkListenTaskDTO listen,
                                                          HomeworkTaskResultsDTO read,
                                                          HomeworkTaskResultsDTO recite) {
        SummaryHomeworkSnapshotDTO snapshot = new SummaryHomeworkSnapshotDTO();
        snapshot.setHomeworkId(homework.getId());
        snapshot.setTitle(homework.getTitle());
        snapshot.setDueAt(homework.getDueAt());
        snapshot.setListen(listen);
        Map<Long, LessonTaskResultDTO> readLessons = new HashMap<>();
        for (LessonTaskResultDTO lesson : read.getLessons()) {
            readLessons.put(lesson.getLessonSnapshotId(), lesson);
        }
        Map<Long, LessonTaskResultDTO> reciteLessons = new HashMap<>();
        for (LessonTaskResultDTO lesson : recite.getLessons()) {
            reciteLessons.put(lesson.getLessonSnapshotId(), lesson);
        }
        for (HomeworkLessonEntity lesson : lessons) {
            SummaryLessonSnapshotDTO lessonSnapshot = new SummaryLessonSnapshotDTO();
            lessonSnapshot.setLessonSnapshotId(lesson.getId());
            lessonSnapshot.setTitle(lesson.getLessonTitle());
            lessonSnapshot.setRead(toTaskSnapshot(lesson, readLessons.get(lesson.getId()),
                    read.getTask() == null ? null : read.getTask().getStatus()));
            lessonSnapshot.setRecite(toTaskSnapshot(lesson, reciteLessons.get(lesson.getId()),
                    recite.getTask() == null ? null : recite.getTask().getStatus()));
            snapshot.getLessons().add(lessonSnapshot);
        }
        return snapshot;
    }

    private SummaryTaskSnapshotDTO toTaskSnapshot(HomeworkLessonEntity lesson, LessonTaskResultDTO resultLesson,
                                                  Integer taskStatus) {
        SummaryTaskSnapshotDTO snapshot = new SummaryTaskSnapshotDTO();
        Map<Integer, SentenceResultDTO> resultMap = new HashMap<>();
        if (resultLesson != null) {
            for (SentenceResultDTO sentence : resultLesson.getSentences()) {
                resultMap.put(sentence.getSeq(), sentence);
            }
        }
        boolean allGood = taskStatus != null && taskStatus == 2;
        boolean any = false;
        for (HomeworkSentenceDTO sentence : HomeworkSnapshotSupport.parse(lesson.getSentenceSnapshot())) {
            SentenceResultDTO result = resultMap.get(sentence.getSeq());
            if (result == null) {
                SentenceResultDTO empty = new SentenceResultDTO();
                empty.setSeq(sentence.getSeq());
                empty.setText(sentence.getText());
                empty.setAttempts(0);
                snapshot.getSentences().add(empty);
                allGood = false;
                continue;
            }
            any = true;
            snapshot.getSentences().add(result);
            if (result.getBestProblemCount() == null || result.getBestProblemCount() > 0
                    || result.getAttempts() == null || result.getAttempts() == 0) {
                allGood = false;
            }
        }
        snapshot.setStatus(allGood ? 2 : any ? 1 : 0);
        return snapshot;
    }

    private SummaryHomeworkSnapshotDTO placeholderHomeworkSnapshot(HomeworkEntity homework,
                                                                   List<HomeworkLessonEntity> lessons) {
        SummaryHomeworkSnapshotDTO snapshot = new SummaryHomeworkSnapshotDTO();
        snapshot.setHomeworkId(homework.getId());
        snapshot.setTitle(homework.getTitle());
        snapshot.setDueAt(homework.getDueAt());
        HomeworkListenTaskDTO listen = new HomeworkListenTaskDTO();
        // 听任务状态 2 表示已完成；占位未加入应为未开始，不能复用汇总的「—」（2）。
        listen.setStatus(0);
        for (HomeworkLessonEntity lesson : homeworkTaskSupport.audioLessons(lessons)) {
            var state = new cn.fish.cloud.classbuddy.core.homework.entity.ListenLessonStateDTO();
            state.setLessonSnapshotId(lesson.getId());
            state.setTitle(lesson.getLessonTitle());
            state.setListenedMs(0);
            state.setCompleted(false);
            listen.getLessons().add(state);
        }
        snapshot.setListen(listen);
        for (HomeworkLessonEntity lesson : lessons) {
            SummaryLessonSnapshotDTO lessonSnapshot = new SummaryLessonSnapshotDTO();
            lessonSnapshot.setLessonSnapshotId(lesson.getId());
            lessonSnapshot.setTitle(lesson.getLessonTitle());
            SummaryTaskSnapshotDTO emptyTask = new SummaryTaskSnapshotDTO();
            emptyTask.setStatus(0);
            for (HomeworkSentenceDTO sentence : HomeworkSnapshotSupport.parse(lesson.getSentenceSnapshot())) {
                SentenceResultDTO empty = new SentenceResultDTO();
                empty.setSeq(sentence.getSeq());
                empty.setText(sentence.getText());
                empty.setAttempts(0);
                emptyTask.getSentences().add(empty);
            }
            lessonSnapshot.setRead(emptyTask);
            lessonSnapshot.setRecite(copyTask(emptyTask));
            snapshot.getLessons().add(lessonSnapshot);
        }
        return snapshot;
    }

    private SummaryTaskSnapshotDTO copyTask(SummaryTaskSnapshotDTO source) {
        SummaryTaskSnapshotDTO copy = new SummaryTaskSnapshotDTO();
        copy.setStatus(source.getStatus());
        copy.setSentences(new ArrayList<>(source.getSentences()));
        return copy;
    }

    private void addWord(List<SummaryCorrectionDTO> words, Set<String> seen, SummaryCorrectionDTO correction) {
        String key = correction.getWord() + "|" + correction.getType();
        if (seen.add(key)) {
            words.add(correction);
        }
    }

    private List<HomeworkEntity> weekHomeworks(Long classId, LocalDate weekStart) {
        List<Long> homeworkIds = homeworkClassDb.queryByClass(classId).stream()
                .map(HomeworkClassEntity::getHomeworkId)
                .distinct()
                .toList();
        if (homeworkIds.isEmpty()) {
            return List.of();
        }
        LocalDateTime start = weekStart.atStartOfDay();
        LocalDateTime end = weekStart.plusDays(7).atStartOfDay();
        return homeworkDb.queryByIds(homeworkIds).stream()
                .filter(homework -> homework.getPublishedAt() != null
                        && !homework.getPublishedAt().isBefore(start)
                        && homework.getPublishedAt().isBefore(end))
                .sorted(Comparator.comparing(HomeworkEntity::getPublishedAt)
                        .thenComparing(HomeworkEntity::getId))
                .toList();
    }

    /**
     * 单行计算结果。
     */
    private record RowComputation(SummaryRowDTO row, SummaryDetailSnapshotDTO snapshot) {
    }

    /**
     * 任务检查结果。
     */
    private record TaskCheck(boolean completed, boolean unfinished, List<SummaryCorrectionDTO> words) {
    }
}
