package cn.fish.cloud.classbuddy.core.homework.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.clazz.support.ClassTeacherAccessSupport;
import cn.fish.cloud.classbuddy.core.errorcode.ClassErrorCode;
import cn.fish.cloud.classbuddy.core.errorcode.HomeworkErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.homework.TeacherHomeworkCoreService;
import cn.fish.cloud.classbuddy.core.homework.entity.ClassBriefDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ClassStudentDetailDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ClassStudentHomeworkDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkEditDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSentenceDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskResultsDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.LessonTaskResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SentenceResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.PendingWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.PublishHomeworkCommand;
import cn.fish.cloud.classbuddy.core.homework.entity.TeacherWritingDetailDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.UpdateHomeworkCommand;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkAccessSupport;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkSnapshotSupport;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkTaskSupport;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkTitleSupport;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkLessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkWritingDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkLessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingEntity;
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

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 老师作业核心服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TeacherHomeworkCoreServiceImpl implements TeacherHomeworkCoreService {

    /** 书写要求最大长度 */
    private static final int WRITING_REQUIREMENT_MAX_LENGTH = 200;

    /** 单次作业课文上限 */
    private static final int LESSON_LIMIT = 20;

    /** 学生作业扫描页大小 */
    private static final long VISIBLE_SCAN_PAGE_SIZE = 100;

    private final HomeworkDb homeworkDb;

    private final HomeworkClassDb homeworkClassDb;

    private final HomeworkLessonDb homeworkLessonDb;

    private final HomeworkWritingDb homeworkWritingDb;

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final ClassTeacherAccessSupport classTeacherAccessSupport;

    private final LessonDb lessonDb;

    private final LessonSentenceDb lessonSentenceDb;

    private final TextbookDb textbookDb;

    private final FileCoreService fileCoreService;

    private final HomeworkAccessSupport homeworkAccessSupport;

    private final HomeworkTaskSupport homeworkTaskSupport;

    private final TransactionTemplate transactionTemplate;

    private final Clock clock;

    @Override
    public HomeworkEditDTO publish(Long teacherId, PublishHomeworkCommand command) {
        PublishHomeworkCommand body = command == null ? new PublishHomeworkCommand() : command;
        List<ClassEntity> classes = requireOwnedClasses(teacherId, body.getClassIds());
        List<Long> lessonIds = normalizeLessonIds(body.getLessonIds());
        String writingRequirement = normalizeWritingRequirement(body.getWritingRequirement());
        LocalDateTime now = LocalDateTime.now(clock);
        if (body.getDueAt() == null || !body.getDueAt().isAfter(now)) {
            throw HomeworkErrorCode.HOMEWORK_PARAM_INVALID.toException();
        }
        LocalDate today = now.toLocalDate();
        List<String> existingTitles = homeworkDb.queryByTeacherPublishedBetween(teacherId,
                        today.atStartOfDay(), today.plusDays(1).atStartOfDay())
                .stream().map(HomeworkEntity::getTitle).toList();
        String title = HomeworkTitleSupport.nextTitle(today, existingTitles);
        List<String> createdFiles = new ArrayList<>();
        try {
            return transactionTemplate.execute(status -> {
                HomeworkEntity homework = new HomeworkEntity();
                homework.setTeacherId(teacherId);
                homework.setTitle(title);
                homework.setWritingRequirement(writingRequirement);
                homework.setDueAt(body.getDueAt());
                homework.setPublishedAt(now);
                homework.setLessonVersion(1);
                homeworkDb.add(homework);
                for (ClassEntity clazz : classes) {
                    HomeworkClassEntity target = new HomeworkClassEntity();
                    target.setHomeworkId(homework.getId());
                    target.setClassId(clazz.getId());
                    homeworkClassDb.add(target);
                }
                for (int i = 0; i < lessonIds.size(); i++) {
                    HomeworkLessonEntity snapshot = buildSnapshot(homework.getId(), lessonIds.get(i), i + 1,
                            createdFiles);
                    homeworkLessonDb.add(snapshot);
                }
                return toEditDto(homework);
            });
        }
        catch (RuntimeException e) {
            deleteFilesQuietly(createdFiles);
            throw e;
        }
    }

    @Override
    public HomeworkEditDTO update(Long teacherId, Long homeworkId, UpdateHomeworkCommand command) {
        HomeworkEntity homework = homeworkAccessSupport.requireOwnedHomework(teacherId, homeworkId);
        UpdateHomeworkCommand body = command == null ? new UpdateHomeworkCommand() : command;
        List<Long> lessonIds = normalizeLessonIds(body.getLessonIds());
        String writingRequirement = normalizeWritingRequirement(body.getWritingRequirement());
        if (body.getDueAt() == null
                || (homework.getPublishedAt() != null && body.getDueAt().isBefore(homework.getPublishedAt()))) {
            throw HomeworkErrorCode.HOMEWORK_PARAM_INVALID.toException();
        }
        List<String> createdFiles = new ArrayList<>();
        List<String> removedFiles = new ArrayList<>();
        HomeworkEditDTO result;
        try {
            result = transactionTemplate.execute(status -> {
                List<HomeworkLessonEntity> current = homeworkLessonDb.queryByHomework(homeworkId);
                if (!sameLessonOrder(current, lessonIds)) {
                    applyLessonChanges(homeworkId, current, lessonIds, createdFiles, removedFiles);
                    homework.setLessonVersion(homework.getLessonVersion() + 1);
                }
                homework.setWritingRequirement(writingRequirement);
                homework.setDueAt(body.getDueAt());
                if (homeworkDb.update(homework) == 0) {
                    throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
                }
                return toEditDto(homework);
            });
        }
        catch (RuntimeException e) {
            deleteFilesQuietly(createdFiles);
            throw e;
        }
        // 事务提交成功后再删除被移除课文的音频副本，回滚时文件仍被原快照引用。
        deleteFilesQuietly(removedFiles);
        return result;
    }

    @Override
    public HomeworkEditDTO detailForTeacher(Long teacherId, Long homeworkId) {
        HomeworkEntity homework = homeworkAccessSupport.requireOwnedHomework(teacherId, homeworkId);
        return toEditDto(homework);
    }

    @Override
    public PageData<HomeworkEditDTO> listForClass(Long teacherId, Long classId, long pageNum, long pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw HomeworkErrorCode.PAGE_INVALID.toException();
        }
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        if (!classTeacherAccessSupport.isClassTeacher(clazz, teacherId)) {
            throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
        }
        List<Long> homeworkIds = homeworkClassDb.queryByClass(classId).stream()
                .map(HomeworkClassEntity::getHomeworkId)
                .distinct()
                .toList();
        List<HomeworkEntity> all = homeworkDb.queryByIds(homeworkIds).stream()
                .sorted((left, right) -> right.getPublishedAt().compareTo(left.getPublishedAt()))
                .toList();
        int from = (int) Math.min(all.size(), (pageNum - 1) * pageSize);
        int to = (int) Math.min(all.size(), from + pageSize);
        List<HomeworkEditDTO> records = all.subList(from, to).stream()
                .map(this::toEditDto)
                .toList();
        return PageData.of(records, pageNum, pageSize, all.size());
    }

    @Override
    public ClassStudentDetailDTO detailForClassMember(Long teacherId, Long classId, Long memberId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        if (!classTeacherAccessSupport.isClassTeacher(clazz, teacherId)) {
            throw ClassErrorCode.CLASS_NOT_FOUND.toException();
        }
        ClassMemberEntity member = memberId == null ? null : classMemberDb.queryById(memberId);
        if (member == null || !classId.equals(member.getClassId())) {
            throw ClassErrorCode.MEMBER_NOT_FOUND.toException();
        }
        ClassStudentDetailDTO detail = new ClassStudentDetailDTO();
        detail.setClassId(classId);
        detail.setClassName(clazz.getName());
        detail.setMemberId(member.getId());
        detail.setDisplayName(member.getDisplayName());
        detail.setJoined(member.getJoined() != null && member.getJoined() == 1);
        detail.setJoinedAt(member.getJoinedAt());
        if (!detail.isJoined() || member.getUserId() == null || member.getJoinedAt() == null) {
            return detail;
        }
        long total = homeworkDb.countVisible(classId, member.getJoinedAt());
        long pageNum = 1;
        while (true) {
            List<HomeworkEntity> page = homeworkDb.queryVisiblePage(classId, member.getJoinedAt(), pageNum,
                    VISIBLE_SCAN_PAGE_SIZE);
            for (HomeworkEntity homework : page) {
                detail.getHomeworks().add(toClassStudentHomework(homework, member.getUserId()));
            }
            if (page.isEmpty() || pageNum * VISIBLE_SCAN_PAGE_SIZE >= total) {
                break;
            }
            pageNum++;
        }
        return detail;
    }

    @Override
    public PageData<PendingWritingDTO> listPendingWritings(Long teacherId, long pageNum, long pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw HomeworkErrorCode.PAGE_INVALID.toException();
        }
        List<PendingWritingDTO> all = collectPendingWritings(teacherId);
        int from = (int) Math.min(all.size(), (pageNum - 1) * pageSize);
        int to = (int) Math.min(all.size(), from + pageSize);
        return PageData.of(all.subList(from, to), pageNum, pageSize, all.size());
    }

    @Override
    public long countPendingWritings(Long teacherId) {
        return collectPendingWritings(teacherId).size();
    }

    @Override
    public TeacherWritingDetailDTO writingForTeacher(Long teacherId, Long homeworkId, Long memberId) {
        HomeworkEntity homework = homeworkAccessSupport.requireTeacherHomework(teacherId, homeworkId);
        ClassMemberEntity member = requireStudentMember(teacherId, homework, memberId);
        ClassEntity clazz = classDb.queryById(member.getClassId());
        TeacherWritingDetailDTO detail = new TeacherWritingDetailDTO();
        detail.setHomeworkId(homework.getId());
        detail.setHomeworkTitle(homework.getTitle());
        detail.setClassId(member.getClassId());
        detail.setClassName(clazz == null ? "" : clazz.getName());
        detail.setMemberId(member.getId());
        detail.setStudentName(member.getDisplayName());
        detail.setWriting(homeworkTaskSupport.writing(homework, member.getUserId()));
        return detail;
    }

    @Override
    public HomeworkWritingDTO gradeWriting(Long teacherId, Long homeworkId, Long memberId, Boolean passed) {
        HomeworkEntity homework = homeworkAccessSupport.requireTeacherHomework(teacherId, homeworkId);
        ClassMemberEntity member = requireStudentMember(teacherId, homework, memberId);
        if (passed == null) {
            throw HomeworkErrorCode.WRITING_GRADE_INVALID.toException();
        }
        HomeworkWritingEntity writing = homeworkWritingDb.query(homeworkId, member.getUserId());
        if (writing == null || writing.getStatus() == null
                || writing.getStatus() == HomeworkTaskSupport.WRITING_NONE) {
            throw HomeworkErrorCode.WRITING_NOT_SUBMITTED.toException();
        }
        writing.setStatus(passed ? HomeworkTaskSupport.WRITING_PASSED : HomeworkTaskSupport.WRITING_REJECTED);
        writing.setGradedAt(LocalDateTime.now());
        writing.setGradedBy(teacherId);
        if (homeworkWritingDb.update(writing) == 0) {
            throw HomeworkErrorCode.WRITING_GRADE_INVALID.toException();
        }
        return homeworkTaskSupport.writing(homework, member.getUserId());
    }

    /**
     * 修改课文列表：复用原快照、新增/删除快照并复制新音频。
     */
    private void applyLessonChanges(Long homeworkId, List<HomeworkLessonEntity> current, List<Long> lessonIds,
                                    List<String> createdFiles, List<String> removedFiles) {
        for (int i = 0; i < current.size(); i++) {
            HomeworkLessonEntity snapshot = current.get(i);
            snapshot.setSort(-(i + 1));
            homeworkLessonDb.update(snapshot);
        }
        Map<Long, List<HomeworkLessonEntity>> byLesson = new HashMap<>();
        for (HomeworkLessonEntity snapshot : current) {
            byLesson.computeIfAbsent(snapshot.getLessonId(), key -> new ArrayList<>()).add(snapshot);
        }
        Set<Long> reused = new HashSet<>();
        for (int i = 0; i < lessonIds.size(); i++) {
            Long lessonId = lessonIds.get(i);
            List<HomeworkLessonEntity> candidates = byLesson.getOrDefault(lessonId, List.of());
            HomeworkLessonEntity matched = null;
            for (HomeworkLessonEntity candidate : candidates) {
                if (!reused.contains(candidate.getId())) {
                    matched = candidate;
                    break;
                }
            }
            if (matched != null) {
                reused.add(matched.getId());
                matched.setSort(i + 1);
                if (homeworkLessonDb.update(matched) == 0) {
                    throw HomeworkErrorCode.LESSON_SNAPSHOT_UNAVAILABLE.toException();
                }
                continue;
            }
            HomeworkLessonEntity snapshot = buildSnapshot(homeworkId, lessonId, i + 1, createdFiles);
            homeworkLessonDb.add(snapshot);
        }
        for (HomeworkLessonEntity snapshot : current) {
            if (reused.contains(snapshot.getId())) {
                continue;
            }
            if (snapshot.getAudioFileId() != null && !snapshot.getAudioFileId().isBlank()) {
                removedFiles.add(snapshot.getAudioFileId());
            }
            homeworkLessonDb.remove(snapshot.getId());
        }
    }

    /**
     * 构建课文快照并复制音频副本。
     */
    private HomeworkLessonEntity buildSnapshot(Long homeworkId, Long lessonId, int sort, List<String> createdFiles) {
        LessonEntity lesson = lessonId == null ? null : lessonDb.queryById(lessonId);
        if (lesson == null) {
            throw HomeworkErrorCode.LESSON_SNAPSHOT_UNAVAILABLE.toException();
        }
        List<LessonSentenceEntity> sentences = lessonSentenceDb.queryByLesson(lessonId);
        if (sentences == null || sentences.isEmpty()) {
            throw HomeworkErrorCode.LESSON_SNAPSHOT_UNAVAILABLE.toException();
        }
        TextbookEntity textbook = lesson.getTextbookId() == null ? null
                : textbookDb.queryById(lesson.getTextbookId());
        HomeworkLessonEntity snapshot = new HomeworkLessonEntity();
        snapshot.setHomeworkId(homeworkId);
        snapshot.setLessonId(lessonId);
        snapshot.setTextbookName(textbook == null ? "" : textbook.getName());
        snapshot.setUnitName(lesson.getUnitName());
        snapshot.setLessonTitle(lesson.getTitle());
        snapshot.setSort(sort);
        snapshot.setSentenceSnapshot(HomeworkSnapshotSupport.toJson(
                HomeworkSnapshotSupport.fromSentences(sentences)));
        if (lesson.getAudioReady() != null && lesson.getAudioReady() == 1) {
            String fileId = lesson.getAudioFileId();
            if (fileId == null || fileId.isBlank() || !fileCoreService.exists(fileId)) {
                throw HomeworkErrorCode.LESSON_SNAPSHOT_UNAVAILABLE.toException();
            }
            String copiedId;
            try {
                copiedId = fileCoreService.copy(fileId);
            }
            catch (RuntimeException e) {
                throw HomeworkErrorCode.LESSON_SNAPSHOT_UNAVAILABLE.toException();
            }
            createdFiles.add(copiedId);
            snapshot.setAudioFileId(copiedId);
            snapshot.setAudioVersion(fileId);
            snapshot.setAudioFileName(lesson.getAudioFileName());
            snapshot.setAudioContentType(lesson.getAudioContentType());
            snapshot.setAudioSize(lesson.getAudioSize());
            snapshot.setAudioDurationMs(lesson.getAudioDurationMs());
            snapshot.setAudioReady(1);
        }
        else {
            snapshot.setAudioReady(0);
        }
        return snapshot;
    }

    private HomeworkEditDTO toEditDto(HomeworkEntity homework) {
        HomeworkEditDTO dto = new HomeworkEditDTO();
        dto.setId(homework.getId());
        dto.setTitle(homework.getTitle());
        dto.setWritingRequirement(homework.getWritingRequirement());
        dto.setDueAt(homework.getDueAt());
        dto.setPublishedAt(homework.getPublishedAt());
        dto.setLessonVersion(homework.getLessonVersion());
        for (ClassEntity clazz : homeworkAccessSupport.targetClasses(homework.getId())) {
            ClassBriefDTO brief = new ClassBriefDTO();
            brief.setId(clazz.getId());
            brief.setName(clazz.getName());
            dto.getClasses().add(brief);
        }
        for (HomeworkLessonEntity snapshot : homeworkLessonDb.queryByHomework(homework.getId())) {
            dto.getLessons().add(HomeworkSnapshotSupport.toDto(snapshot));
        }
        return dto;
    }

    private List<ClassEntity> requireOwnedClasses(Long teacherId, List<Long> classIds) {
        if (classIds == null || classIds.isEmpty() || classIds.contains(null)) {
            throw HomeworkErrorCode.HOMEWORK_PARAM_INVALID.toException();
        }
        LinkedHashSet<Long> distinct = new LinkedHashSet<>(classIds);
        if (distinct.size() != classIds.size()) {
            throw HomeworkErrorCode.HOMEWORK_PARAM_INVALID.toException();
        }
        List<ClassEntity> classes = new ArrayList<>(distinct.size());
        for (Long classId : distinct) {
            ClassEntity clazz = classDb.queryById(classId);
            if (clazz == null || teacherId == null || !teacherId.equals(clazz.getTeacherId())) {
                throw HomeworkErrorCode.HOMEWORK_PARAM_INVALID.toException();
            }
            classes.add(clazz);
        }
        return classes;
    }

    private List<Long> normalizeLessonIds(List<Long> lessonIds) {
        if (lessonIds == null || lessonIds.isEmpty()) {
            throw HomeworkErrorCode.HOMEWORK_LESSON_COUNT_INVALID.toException();
        }
        if (lessonIds.contains(null)) {
            throw HomeworkErrorCode.HOMEWORK_LESSON_COUNT_INVALID.toException();
        }
        Set<Long> distinct = new LinkedHashSet<>(lessonIds);
        if (distinct.size() != lessonIds.size()) {
            throw HomeworkErrorCode.HOMEWORK_LESSON_DUPLICATED.toException();
        }
        if (lessonIds.size() > LESSON_LIMIT) {
            throw HomeworkErrorCode.HOMEWORK_LESSON_COUNT_INVALID.toException();
        }
        return new ArrayList<>(lessonIds);
    }

    private String normalizeWritingRequirement(String writingRequirement) {
        String text = writingRequirement == null ? "" : writingRequirement.trim();
        if (text.isEmpty() || text.length() > WRITING_REQUIREMENT_MAX_LENGTH) {
            throw HomeworkErrorCode.HOMEWORK_PARAM_INVALID.toException();
        }
        return text;
    }

    private boolean sameLessonOrder(List<HomeworkLessonEntity> current, List<Long> lessonIds) {
        if (current.size() != lessonIds.size()) {
            return false;
        }
        for (int i = 0; i < current.size(); i++) {
            if (!lessonIds.get(i).equals(current.get(i).getLessonId())) {
                return false;
            }
        }
        return true;
    }

    private ClassStudentHomeworkDTO toClassStudentHomework(HomeworkEntity homework, Long userId) {
        ClassStudentHomeworkDTO dto = new ClassStudentHomeworkDTO();
        dto.setHomeworkId(homework.getId());
        dto.setTitle(homework.getTitle());
        dto.setPublishedAt(homework.getPublishedAt());
        dto.setDueAt(homework.getDueAt());
        List<HomeworkLessonEntity> lessons = homeworkTaskSupport.lessons(homework.getId());
        dto.setListen(homeworkTaskSupport.listenTask(homework, lessons, userId));
        HomeworkTaskResultsDTO read = homeworkTaskSupport.taskResults(homework, lessons, userId,
                HomeworkTaskSupport.TASK_READ);
        HomeworkTaskResultsDTO recite = homeworkTaskSupport.taskResults(homework, lessons, userId,
                HomeworkTaskSupport.TASK_RECITE);
        fillMissingSentences(lessons, read);
        fillMissingSentences(lessons, recite);
        dto.setRead(read);
        dto.setRecite(recite);
        dto.setWriting(homeworkTaskSupport.writing(homework, userId));
        return dto;
    }

    private void fillMissingSentences(List<HomeworkLessonEntity> lessons, HomeworkTaskResultsDTO results) {
        Map<Long, LessonTaskResultDTO> byLesson = new HashMap<>();
        for (LessonTaskResultDTO lesson : results.getLessons()) {
            byLesson.put(lesson.getLessonSnapshotId(), lesson);
        }
        List<LessonTaskResultDTO> filledLessons = new ArrayList<>();
        for (HomeworkLessonEntity lesson : lessons) {
            LessonTaskResultDTO source = byLesson.get(lesson.getId());
            if (source == null) {
                source = new LessonTaskResultDTO();
                source.setLessonSnapshotId(lesson.getId());
                source.setTitle(lesson.getLessonTitle());
            }
            Map<Integer, SentenceResultDTO> bySeq = new HashMap<>();
            for (SentenceResultDTO sentence : source.getSentences()) {
                bySeq.put(sentence.getSeq(), sentence);
            }
            List<SentenceResultDTO> filled = new ArrayList<>();
            for (HomeworkSentenceDTO sentence : HomeworkSnapshotSupport.parse(lesson.getSentenceSnapshot())) {
                SentenceResultDTO result = bySeq.get(sentence.getSeq());
                if (result == null) {
                    result = new SentenceResultDTO();
                    result.setSeq(sentence.getSeq());
                    result.setText(sentence.getText());
                    result.setAttempts(0);
                }
                else if (result.getText() == null) {
                    result.setText(sentence.getText());
                }
                filled.add(result);
            }
            source.setSentences(filled);
            filledLessons.add(source);
        }
        results.setLessons(filledLessons);
    }

    private List<PendingWritingDTO> collectPendingWritings(Long teacherId) {
        List<ClassEntity> classes = classTeacherAccessSupport.listTeacherClasses(teacherId);
        if (classes.isEmpty()) {
            return List.of();
        }
        Map<Long, ClassEntity> classById = new LinkedHashMap<>();
        Map<Long, Set<Long>> classIdsByHomework = new LinkedHashMap<>();
        for (ClassEntity clazz : classes) {
            classById.put(clazz.getId(), clazz);
            for (HomeworkClassEntity target : homeworkClassDb.queryByClass(clazz.getId())) {
                if (target.getHomeworkId() == null) {
                    continue;
                }
                classIdsByHomework.computeIfAbsent(target.getHomeworkId(), key -> new LinkedHashSet<>())
                        .add(clazz.getId());
            }
        }
        if (classIdsByHomework.isEmpty()) {
            return List.of();
        }
        List<HomeworkWritingEntity> writings = homeworkWritingDb.queryPendingByHomeworkIds(
                new ArrayList<>(classIdsByHomework.keySet()));
        List<PendingWritingDTO> result = new ArrayList<>();
        Map<Long, HomeworkEntity> homeworkCache = new HashMap<>();
        Map<String, ClassMemberEntity> memberCache = new HashMap<>();
        for (HomeworkWritingEntity writing : writings) {
            if (writing.getUserId() == null) {
                continue;
            }
            Set<Long> classIds = classIdsByHomework.get(writing.getHomeworkId());
            if (classIds == null) {
                continue;
            }
            HomeworkEntity homework = homeworkCache.get(writing.getHomeworkId());
            if (homework == null) {
                homework = homeworkDb.queryById(writing.getHomeworkId());
                if (homework == null) {
                    continue;
                }
                homeworkCache.put(writing.getHomeworkId(), homework);
            }
            for (Long classId : classIds) {
                ClassEntity clazz = classById.get(classId);
                if (clazz == null) {
                    continue;
                }
                String memberKey = classId + ":" + writing.getUserId();
                ClassMemberEntity member = memberCache.get(memberKey);
                if (member == null) {
                    member = classMemberDb.queryByClassAndUser(classId, writing.getUserId());
                    if (member == null) {
                        continue;
                    }
                    memberCache.put(memberKey, member);
                }
                if (member.getJoined() == null || member.getJoined() != 1) {
                    continue;
                }
                if (homework.getPublishedAt() != null && member.getJoinedAt() != null
                        && homework.getPublishedAt().isBefore(member.getJoinedAt())) {
                    continue;
                }
                PendingWritingDTO dto = new PendingWritingDTO();
                dto.setHomeworkId(homework.getId());
                dto.setHomeworkTitle(homework.getTitle());
                dto.setClassId(clazz.getId());
                dto.setClassName(clazz.getName());
                dto.setMemberId(member.getId());
                dto.setStudentName(member.getDisplayName());
                dto.setSubmittedAt(writing.getSubmittedAt());
                result.add(dto);
                break;
            }
        }
        return result;
    }

    private ClassMemberEntity requireStudentMember(Long teacherId, HomeworkEntity homework, Long memberId) {
        ClassMemberEntity member = memberId == null ? null : classMemberDb.queryById(memberId);
        if (member == null || member.getUserId() == null
                || member.getJoined() == null || member.getJoined() != 1) {
            throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
        }
        for (ClassEntity clazz : homeworkAccessSupport.targetClasses(homework.getId())) {
            if (!clazz.getId().equals(member.getClassId())
                    || !classTeacherAccessSupport.isClassTeacher(clazz, teacherId)) {
                continue;
            }
            return member;
        }
        throw HomeworkErrorCode.HOMEWORK_NOT_FOUND.toException();
    }

    private void deleteFilesQuietly(List<String> fileIds) {
        for (String fileId : fileIds) {
            if (fileId == null || fileId.isBlank()) {
                continue;
            }
            try {
                fileCoreService.delete(fileId);
            }
            catch (RuntimeException e) {
                log.warn("删除作业快照音频文件失败，fileId={}", fileId, e);
            }
        }
    }
}
