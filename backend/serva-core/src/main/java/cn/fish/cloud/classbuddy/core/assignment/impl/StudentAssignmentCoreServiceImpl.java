package cn.fish.cloud.classbuddy.core.assignment.impl;

import cn.fish.cloud.classbuddy.core.assignment.StudentAssignmentCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentDetailDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherFileDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOverviewClass;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOverviewDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOverviewItem;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOverviewTask;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentRecordingDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentRecordingResultDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionRecordingsDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSentenceDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentTextbookPreview;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentAccessSupport;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentProgressSupport;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentSnapshotSupport;
import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadRegistrationDTO;
import cn.fish.cloud.classbuddy.core.speech.SpeechCoreService;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentOtherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentOtherFileDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentRecordingDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentSectionDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentTagDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentOtherEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentOtherFileEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentRecordingEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentTagEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 学生作业核心服务实现。
 *
 * <p>可见性为「目标班级当前成员且发布时间不早于加入时间」；读有效/背达标按录音当前总分
 * （老师改分优先）实时聚合；其它作业未提交时始终以状态 0 存在。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudentAssignmentCoreServiceImpl implements StudentAssignmentCoreService {

    /** 其它作业附件数量上限 */
    private static final int OTHER_FILE_LIMIT = 5;

    /** 其它作业附件大小上限（字节） */
    private static final long OTHER_FILE_MAX_SIZE = 20L * 1024 * 1024;

    /** 其它作业说明最大长度 */
    private static final int OTHER_NOTE_MAX_LENGTH = 500;

    /** 其它作业附件允许的 Content-Type */
    private static final Set<String> OTHER_FILE_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");

    /** 其它作业状态：未提交 */
    private static final int OTHER_STATUS_NONE = 0;

    /** 其它作业状态：待批改 */
    private static final int OTHER_STATUS_PENDING = 1;

    /** 其它作业状态：通过 */
    private static final int OTHER_STATUS_PASSED = 2;

    /** 其它作业状态：不通过 */
    private static final int OTHER_STATUS_REJECTED = 3;

    private final ClassMemberDb classMemberDb;

    private final ClassDb classDb;

    private final AssignmentDb assignmentDb;

    private final AssignmentClassDb assignmentClassDb;

    private final AssignmentSectionDb assignmentSectionDb;

    private final AssignmentRecordingDb assignmentRecordingDb;

    private final AssignmentOtherDb assignmentOtherDb;

    private final AssignmentOtherFileDb assignmentOtherFileDb;

    private final AssignmentTagDb assignmentTagDb;

    private final AssignmentAccessSupport assignmentAccessSupport;

    private final AssignmentProgressSupport assignmentProgressSupport;

    private final AssignmentSnapshotSupport assignmentSnapshotSupport;

    private final FileCoreService fileCoreService;

    private final SpeechCoreService speechCoreService;

    private final TransactionTemplate transactionTemplate;

    private final Clock clock;

    @Override
    public AssignmentOverviewDTO overview(Long userId) {
        AssignmentOverviewDTO result = new AssignmentOverviewDTO();
        List<ClassMemberEntity> memberships = userId == null ? List.of()
                : classMemberDb.queryJoinedByUser(userId);
        if (memberships.isEmpty()) {
            return result;
        }
        List<Long> membershipClassIds = memberships.stream()
                .map(ClassMemberEntity::getClassId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        Map<Long, ClassEntity> classById = new HashMap<>();
        for (ClassEntity clazz : classDb.queryByIds(membershipClassIds)) {
            classById.put(clazz.getId(), clazz);
        }
        Map<Long, ClassMemberEntity> memberByClass = new LinkedHashMap<>();
        Map<Long, AssignmentOverviewClass> overviewClassById = new LinkedHashMap<>();
        for (ClassMemberEntity member : memberships) {
            if (member == null || member.getClassId() == null || member.getJoined() == null
                    || member.getJoined() != 1) {
                continue;
            }
            ClassEntity clazz = classById.get(member.getClassId());
            if (clazz == null) {
                continue;
            }
            memberByClass.put(clazz.getId(), member);
            AssignmentOverviewClass item = new AssignmentOverviewClass();
            item.setId(clazz.getId());
            item.setName(clazz.getName());
            overviewClassById.put(clazz.getId(), item);
        }
        if (memberByClass.isEmpty()) {
            return result;
        }
        List<AssignmentClassEntity> relations =
                assignmentClassDb.queryByClasses(new ArrayList<>(memberByClass.keySet()));
        Map<Long, LinkedHashSet<Long>> classIdsByAssignment = new LinkedHashMap<>();
        for (AssignmentClassEntity relation : relations) {
            if (relation == null || relation.getAssignmentId() == null
                    || !memberByClass.containsKey(relation.getClassId())) {
                continue;
            }
            classIdsByAssignment.computeIfAbsent(relation.getAssignmentId(), key -> new LinkedHashSet<>())
                    .add(relation.getClassId());
        }
        if (classIdsByAssignment.isEmpty()) {
            result.getClasses().addAll(overviewClassById.values());
            return result;
        }
        List<AssignmentEntity> assignments = assignmentDb.queryByIds(new ArrayList<>(classIdsByAssignment.keySet()));
        assignments = new ArrayList<>(assignments);
        assignments.sort(Comparator
                .comparing(AssignmentEntity::getPublishedAt,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(AssignmentEntity::getId, Comparator.nullsLast(Comparator.reverseOrder())));
        Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment = new HashMap<>();
        List<Long> visibleAssignmentIds = new ArrayList<>();
        for (AssignmentEntity assignment : assignments) {
            if (assignment != null && hasVisibleClass(assignment, classIdsByAssignment.get(assignment.getId()),
                    memberByClass)) {
                visibleAssignmentIds.add(assignment.getId());
            }
        }
        if (visibleAssignmentIds.isEmpty()) {
            result.getClasses().addAll(overviewClassById.values());
            return result;
        }
        for (Map.Entry<Long, List<AssignmentSectionEntity>> entry
                : groupSections(assignmentSectionDb.queryByAssignments(visibleAssignmentIds)).entrySet()) {
            sectionsByAssignment.put(entry.getKey(), entry.getValue());
        }
        Map<Long, AssignmentOtherEntity> otherByAssignment = new HashMap<>();
        for (AssignmentOtherEntity other : assignmentOtherDb.queryByAssignmentsAndUser(visibleAssignmentIds, userId)) {
            if (other != null) {
                otherByAssignment.put(other.getAssignmentId(), other);
            }
        }
        for (AssignmentEntity assignment : assignments) {
            if (assignment == null || !visibleAssignmentIds.contains(assignment.getId())) {
                continue;
            }
            List<AssignmentSectionEntity> sections = sectionsByAssignment.getOrDefault(assignment.getId(),
                    List.of());
            Map<Long, Integer> readCounts = assignmentProgressSupport.readValidCounts(assignment, userId);
            Set<Long> recitePassed = assignmentProgressSupport.recitePassedSections(assignment, userId);
            AssignmentOtherEntity other = otherByAssignment.get(assignment.getId());
            int otherStatus = other == null || other.getStatus() == null ? OTHER_STATUS_NONE : other.getStatus();
            Integer manualScore = other == null ? null : other.getManualScore();
            int readRequired = assignmentProgressSupport.readValidCount(assignment);
            int readTotal = 0;
            int readDone = 0;
            int reciteTotal = 0;
            int reciteDone = 0;
            List<AssignmentOverviewTask> tasks = new ArrayList<>();
            for (AssignmentSectionEntity section : sections) {
                if (section == null) {
                    continue;
                }
                if (isReadEnabled(section)) {
                    int valid = readCounts.getOrDefault(section.getId(), 0);
                    tasks.add(readTask(section, valid, readRequired, valid >= readRequired));
                    readTotal++;
                    if (valid >= readRequired) {
                        readDone++;
                    }
                }
                if (isReciteEnabled(section)) {
                    boolean completed = recitePassed.contains(section.getId());
                    tasks.add(reciteTask(section, completed));
                    reciteTotal++;
                    if (completed) {
                        reciteDone++;
                    }
                }
            }
            tasks.add(otherTask(otherStatus, manualScore, assignment.getOtherDescription()));
            boolean readCompleted = assignmentProgressSupport.readCompleted(assignment, sections, readCounts);
            boolean reciteCompleted = assignmentProgressSupport.reciteCompleted(assignment, sections,
                    recitePassed);
            boolean pending = !readCompleted || !reciteCompleted || otherStatus == OTHER_STATUS_NONE;
            for (Long classId : classIdsByAssignment.getOrDefault(assignment.getId(), new LinkedHashSet<>())) {
                ClassMemberEntity member = memberByClass.get(classId);
                if (member == null || !isVisible(assignment, member)) {
                    continue;
                }
                AssignmentOverviewItem item = new AssignmentOverviewItem();
                item.setAssignmentId(assignment.getId());
                item.setClassId(classId);
                item.setClassName(overviewClassById.get(classId).getName());
                item.setTitle(assignment.getTitle());
                AssignmentSectionEntity first = sections.isEmpty() ? null : sections.get(0);
                item.setTextbookName(first == null ? "" : nullToEmpty(first.getTextbookName()));
                item.setUnitName(first == null ? "" : nullToEmpty(first.getUnitName()));
                item.setLessonTitle(first == null ? "" : nullToEmpty(first.getLessonTitle()));
                item.setDueAt(assignment.getDueAt());
                item.setPublishedAt(assignment.getPublishedAt());
                item.setReadScoreLine(assignmentProgressSupport.readScoreLine(assignment));
                item.setReciteScoreLine(assignmentProgressSupport.reciteScoreLine(assignment));
                item.setReadSectionTotal(readTotal);
                item.setReadSectionDone(readDone);
                item.setReciteSectionTotal(reciteTotal);
                item.setReciteSectionDone(reciteDone);
                item.setOtherStatus(otherStatus);
                item.setTasks(tasks);
                result.getItems().add(item);
                if (pending) {
                    overviewClassById.get(classId).setPendingCount(
                            overviewClassById.get(classId).getPendingCount() + 1);
                }
            }
        }
        result.getClasses().addAll(overviewClassById.values());
        if (!result.getItems().isEmpty()) {
            result.setTextbook(textbookPreview(result.getItems().get(0), sectionsByAssignment));
        }
        return result;
    }

    @Override
    public AssignmentDetailDTO detail(Long userId, Long assignmentId) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        List<AssignmentSectionEntity> entities = assignmentSectionDb.queryByAssignment(assignment.getId());
        Map<Long, Integer> readCounts = assignmentProgressSupport.readValidCounts(assignment, userId);
        Set<Long> recitePassed = assignmentProgressSupport.recitePassedSections(assignment, userId);
        int readRequired = assignmentProgressSupport.readValidCount(assignment);
        AssignmentDetailDTO detail = new AssignmentDetailDTO();
        detail.setId(assignment.getId());
        detail.setTitle(assignment.getTitle());
        detail.setReadScoreLine(assignmentProgressSupport.readScoreLine(assignment));
        detail.setReadValidCount(readRequired);
        detail.setReciteScoreLine(assignmentProgressSupport.reciteScoreLine(assignment));
        detail.setOtherDescription(nullToEmpty(assignment.getOtherDescription()));
        detail.setDueAt(assignment.getDueAt());
        detail.setPublishedAt(assignment.getPublishedAt());
        for (ClassEntity clazz : assignmentAccessSupport.listTargetClasses(assignment.getId())) {
            detail.getClassIds().add(clazz.getId());
            detail.getClassNames().add(clazz.getName());
        }
        for (AssignmentTagEntity tag : assignmentTagDb.queryByAssignment(assignment.getId())) {
            detail.getOtherTags().add(tag.getName());
        }
        List<AssignmentSectionDTO> sections = new ArrayList<>();
        for (AssignmentSectionEntity entity : entities) {
            AssignmentSectionDTO section = toSectionDto(entity);
            int valid = readCounts.getOrDefault(entity.getId(), 0);
            section.setMyReadValidCount(valid);
            section.setMyReadCompleted(isReadEnabled(entity) && valid >= readRequired);
            section.setMyRecitePassed(recitePassed.contains(entity.getId()));
            sections.add(section);
        }
        detail.setSections(sections);
        detail.setLessons(assignmentSnapshotSupport.groupLessons(sections));
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignment.getId(), userId);
        detail.setOtherStatus(other == null || other.getStatus() == null ? OTHER_STATUS_NONE : other.getStatus());
        detail.setManualScore(other == null ? null : other.getManualScore());
        detail.setReadCompleted(assignmentProgressSupport.readCompleted(assignment, entities, readCounts));
        detail.setReciteCompleted(assignmentProgressSupport.reciteCompleted(assignment, entities, recitePassed));
        return detail;
    }

    @Override
    public AssignmentRecordingResultDTO submitRecording(Long userId, Long assignmentId, Long sectionId,
                                                        Integer mode, String rawResult) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        AssignmentSectionEntity section = querySection(sectionId);
        if (section == null || !assignment.getId().equals(section.getAssignmentId())) {
            throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
        }
        int resolvedMode = requireRecordingMode(section, mode);
        String referenceText = referenceText(section);
        SpeechReportDTO report = speechCoreService.parseReport(referenceText, rawResult);
        LocalDateTime now = LocalDateTime.now(clock);
        AssignmentRecordingEntity recording = new AssignmentRecordingEntity();
        recording.setAssignmentId(assignment.getId());
        recording.setUserId(userId);
        recording.setSectionId(section.getId());
        recording.setMode(resolvedMode);
        recording.setSystemScore(report.getScore());
        recording.setAccuracy(report.getAccuracy());
        recording.setFluency(report.getFluency());
        recording.setCompletion(report.getCompletion());
        recording.setReportJson(JSON.toJSONString(report));
        recording.setSubmittedAt(now);
        assignmentRecordingDb.add(recording);
        return recordingResult(assignment, section, recording, resolvedMode);
    }

    @Override
    public AssignmentSectionRecordingsDTO sectionRecordings(Long userId, Long assignmentId, Long sectionId,
                                                            Integer mode) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        AssignmentSectionEntity section = querySection(sectionId);
        if (section == null || !assignment.getId().equals(section.getAssignmentId())) {
            throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
        }
        int resolvedMode = resolveMode(section, mode);
        int scoreLine = resolvedMode == AssignmentProgressSupport.MODE_READ
                ? assignmentProgressSupport.readScoreLine(assignment)
                : assignmentProgressSupport.reciteScoreLine(assignment);
        AssignmentSectionRecordingsDTO result = new AssignmentSectionRecordingsDTO();
        result.setSectionId(section.getId());
        result.setMode(resolvedMode);
        for (AssignmentRecordingEntity recording : assignmentRecordingDb.queryBySectionAndUser(section.getId(),
                userId, resolvedMode)) {
            result.getRecordings().add(toRecordingDto(recording, scoreLine));
        }
        fillSectionProgress(result, assignment, section, userId);
        return result;
    }

    @Override
    public AssignmentOtherDTO other(Long userId, Long assignmentId) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        return toOtherDto(assignment, userId, LocalDateTime.now(clock));
    }

    @Override
    public UploadGrantDTO requestOtherUpload(Long userId, Long assignmentId, String fileName, String contentType,
                                             Long size) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        requireModifiable(assignment, LocalDateTime.now(clock));
        String normalizedType = validateOtherFile(contentType, size);
        requireOtherQuota(assignment.getId(), userId);
        return fileCoreService.grantUpload(fileName, normalizedType, size, userId);
    }

    @Override
    public AssignmentOtherDTO completeOtherUpload(Long userId, Long assignmentId, String uploadToken) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        requireModifiable(assignment, LocalDateTime.now(clock));
        UploadRegistrationDTO registration = fileCoreService.resolveUpload(uploadToken, userId);
        validateOtherFile(registration.contentType(), registration.size());
        requireOtherQuota(assignment.getId(), userId);
        String fileId = registration.fileId();
        fileCoreService.promoteUpload(fileId, registration.size());
        LocalDateTime now = LocalDateTime.now(clock);
        try {
            return transactionTemplate.execute(status -> {
                AssignmentOtherEntity other = ensureOther(assignment.getId(), userId);
                resetGradeIfNeeded(other);
                int sort = (int) assignmentOtherFileDb.countByOther(other.getId()) + 1;
                AssignmentOtherFileEntity file = new AssignmentOtherFileEntity();
                file.setOtherId(other.getId());
                file.setFileId(fileId);
                file.setFileName(nullToEmpty(registration.fileName()));
                file.setContentType(registration.contentType());
                file.setSize(registration.size());
                file.setSort(sort);
                assignmentOtherFileDb.add(file);
                return toOtherDto(assignment, userId, now);
            });
        }
        catch (RuntimeException e) {
            deleteFileQuietly(fileId);
            throw e;
        }
    }

    @Override
    public AssignmentOtherDTO deleteOtherFile(Long userId, Long assignmentId, Long fileId) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        requireModifiable(assignment, LocalDateTime.now(clock));
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignment.getId(), userId);
        AssignmentOtherFileEntity file = fileId == null ? null : assignmentOtherFileDb.queryById(fileId);
        if (other == null || file == null || !other.getId().equals(file.getOtherId())) {
            throw AssignmentErrorCode.OTHER_FILE_NOT_FOUND.toException();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        AssignmentOtherDTO result = transactionTemplate.execute(status -> {
            assignmentOtherFileDb.removeById(file.getId());
            AssignmentOtherEntity latest = assignmentOtherDb.queryById(other.getId());
            if (latest != null) {
                resetGradeIfNeeded(latest);
            }
            return toOtherDto(assignment, userId, now);
        });
        deleteFileQuietly(file.getFileId());
        return result;
    }

    @Override
    public AssignmentOtherDTO submitOther(Long userId, Long assignmentId, String note) {
        AssignmentEntity assignment = requireVisibleAssignment(userId, assignmentId);
        LocalDateTime now = LocalDateTime.now(clock);
        requireModifiable(assignment, now);
        String text = note == null ? "" : note.trim();
        if (text.length() > OTHER_NOTE_MAX_LENGTH) {
            throw AssignmentErrorCode.ASSIGNMENT_OTHER_DESCRIPTION_INVALID.toException();
        }
        return transactionTemplate.execute(status -> {
            AssignmentOtherEntity other = ensureOther(assignment.getId(), userId);
            boolean graded = isGraded(other.getStatus());
            other.setNote(text);
            other.setStatus(OTHER_STATUS_PENDING);
            other.setSubmittedAt(now);
            assignmentOtherDb.update(other);
            if (graded) {
                assignmentOtherDb.clearGrade(other.getId());
            }
            return toOtherDto(assignment, userId, now);
        });
    }

    private AssignmentEntity requireVisibleAssignment(Long userId, Long assignmentId) {
        AssignmentEntity assignment = assignmentAccessSupport.requireAssignment(assignmentId);
        assignmentAccessSupport.requireVisibleMember(assignment, userId);
        return assignment;
    }

    private AssignmentSectionEntity querySection(Long sectionId) {
        if (sectionId == null) {
            return null;
        }
        List<AssignmentSectionEntity> sections = assignmentSectionDb.queryByIds(List.of(sectionId));
        return sections.isEmpty() ? null : sections.get(0);
    }

    private boolean hasVisibleClass(AssignmentEntity assignment, Set<Long> classIds,
                                    Map<Long, ClassMemberEntity> memberByClass) {
        if (classIds == null || classIds.isEmpty()) {
            return false;
        }
        for (Long classId : classIds) {
            ClassMemberEntity member = memberByClass.get(classId);
            if (member != null && isVisible(assignment, member)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 学生可见：发布时间不早于加入时间。
     */
    private static boolean isVisible(AssignmentEntity assignment, ClassMemberEntity member) {
        return assignment.getPublishedAt() == null || member.getJoinedAt() == null
                || !assignment.getPublishedAt().isBefore(member.getJoinedAt());
    }

    private Map<Long, List<AssignmentSectionEntity>> groupSections(List<AssignmentSectionEntity> sections) {
        Map<Long, List<AssignmentSectionEntity>> grouped = new HashMap<>();
        for (AssignmentSectionEntity section : sections) {
            if (section != null && section.getAssignmentId() != null) {
                grouped.computeIfAbsent(section.getAssignmentId(), key -> new ArrayList<>()).add(section);
            }
        }
        for (List<AssignmentSectionEntity> items : grouped.values()) {
            items.sort(Comparator
                    .comparingInt((AssignmentSectionEntity item) -> intValue(item.getSort()))
                    .thenComparing(AssignmentSectionEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        }
        return grouped;
    }

    private AssignmentOverviewTask readTask(AssignmentSectionEntity section, int valid, int required,
                                            boolean completed) {
        AssignmentOverviewTask task = new AssignmentOverviewTask();
        task.setType("READ");
        task.setSectionId(section.getId());
        task.setPageNo(section.getPageNo());
        task.setSectionCode(section.getSectionCode());
        task.setSectionTitle(section.getSectionTitle());
        task.setReadValidCount(valid);
        task.setReadRequiredCount(required);
        task.setCompleted(completed);
        return task;
    }

    private AssignmentOverviewTask reciteTask(AssignmentSectionEntity section, boolean completed) {
        AssignmentOverviewTask task = new AssignmentOverviewTask();
        task.setType("RECITE");
        task.setSectionId(section.getId());
        task.setPageNo(section.getPageNo());
        task.setSectionCode(section.getSectionCode());
        task.setSectionTitle(section.getSectionTitle());
        task.setCompleted(completed);
        return task;
    }

    private AssignmentOverviewTask otherTask(int status, Integer manualScore, String description) {
        AssignmentOverviewTask task = new AssignmentOverviewTask();
        task.setType("OTHER");
        task.setOtherStatus(status);
        task.setManualScore(manualScore);
        task.setDescription(nullToEmpty(description));
        return task;
    }

    private AssignmentTextbookPreview textbookPreview(AssignmentOverviewItem firstItem,
                                                      Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment) {
        List<AssignmentSectionEntity> sections = sectionsByAssignment.get(firstItem.getAssignmentId());
        if (sections == null || sections.isEmpty()) {
            return null;
        }
        AssignmentSectionEntity first = sections.get(0);
        AssignmentTextbookPreview preview = new AssignmentTextbookPreview();
        preview.setAssignmentId(firstItem.getAssignmentId());
        preview.setLessonId(first.getSourceLessonId());
        preview.setTextbookName(nullToEmpty(first.getTextbookName()));
        preview.setUnitName(nullToEmpty(first.getUnitName()));
        preview.setLessonTitle(nullToEmpty(first.getLessonTitle()));
        List<Integer> pageNos = new ArrayList<>();
        for (AssignmentSectionEntity section : sections) {
            if (!sameLesson(section, first)) {
                continue;
            }
            Integer pageNo = section.getPageNo();
            if (pageNo != null && !pageNos.contains(pageNo)) {
                pageNos.add(pageNo);
            }
        }
        pageNos.sort(Comparator.naturalOrder());
        preview.setPageNos(pageNos);
        preview.setPageCount(pageNos.size());
        preview.setSectionId(first.getId());
        preview.setSectionTitle(first.getSectionTitle());
        preview.setPageImageUrl(signOrNull(first.getPageImageFileId(), first.getPageImageContentType()));
        return preview;
    }

    private static boolean sameLesson(AssignmentSectionEntity section, AssignmentSectionEntity first) {
        if (first.getSourceLessonId() == null) {
            return section.getSourceLessonId() == null;
        }
        return first.getSourceLessonId().equals(section.getSourceLessonId());
    }

    private AssignmentSectionDTO toSectionDto(AssignmentSectionEntity entity) {
        String pageImageUrl = signOrNull(entity.getPageImageFileId(), entity.getPageImageContentType());
        String audioUrl = signOrNull(entity.getAudioFileId(), entity.getAudioContentType());
        return assignmentSnapshotSupport.toDto(entity, pageImageUrl, audioUrl);
    }

    /**
     * 解析录音请求的模式：1 读需选读，2 背需选背。
     */
    private int requireRecordingMode(AssignmentSectionEntity section, Integer mode) {
        int value = mode == null ? 0 : mode;
        if (value == AssignmentProgressSupport.MODE_READ && isReadEnabled(section)) {
            return value;
        }
        if (value == AssignmentProgressSupport.MODE_RECITE && isReciteEnabled(section)) {
            return value;
        }
        throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
    }

    /**
     * 查询录音时确定模式；未传时优先读、其次背。
     */
    private int resolveMode(AssignmentSectionEntity section, Integer mode) {
        if (mode != null) {
            return requireRecordingMode(section, mode);
        }
        if (isReadEnabled(section)) {
            return AssignmentProgressSupport.MODE_READ;
        }
        if (isReciteEnabled(section)) {
            return AssignmentProgressSupport.MODE_RECITE;
        }
        throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
    }

    /**
     * 参考文本：句子快照用空格连接，无句子时退回板块文字快照。
     */
    private String referenceText(AssignmentSectionEntity section) {
        StringBuilder builder = new StringBuilder();
        for (AssignmentSentenceDTO sentence : parseSentences(section.getSentenceSnapshot())) {
            if (sentence == null || sentence.getText() == null || sentence.getText().isBlank()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(sentence.getText().trim());
        }
        String text = builder.toString().trim();
        if (!text.isEmpty()) {
            return text;
        }
        return nullToEmpty(section.getTextSnapshot()).trim();
    }

    private List<AssignmentSentenceDTO> parseSentences(String snapshot) {
        if (snapshot == null || snapshot.isBlank()) {
            return List.of();
        }
        try {
            List<AssignmentSentenceDTO> sentences = JSON.parseArray(snapshot, AssignmentSentenceDTO.class);
            return sentences == null ? List.of() : sentences;
        }
        catch (RuntimeException e) {
            return List.of();
        }
    }

    private AssignmentRecordingResultDTO recordingResult(AssignmentEntity assignment,
                                                         AssignmentSectionEntity section,
                                                         AssignmentRecordingEntity recording, int mode) {
        int scoreLine = mode == AssignmentProgressSupport.MODE_READ
                ? assignmentProgressSupport.readScoreLine(assignment)
                : assignmentProgressSupport.reciteScoreLine(assignment);
        AssignmentRecordingResultDTO result = new AssignmentRecordingResultDTO();
        AssignmentRecordingDTO dto = toRecordingDto(recording, scoreLine);
        result.setRecording(dto);
        result.setReport(dto.getReport());
        fillSectionProgress(result, assignment, section, recording.getUserId());
        return result;
    }

    private AssignmentRecordingDTO toRecordingDto(AssignmentRecordingEntity entity, int scoreLine) {
        AssignmentRecordingDTO dto = new AssignmentRecordingDTO();
        dto.setId(entity.getId());
        dto.setMode(entity.getMode() == null ? 0 : entity.getMode());
        dto.setSystemScore(entity.getSystemScore() == null ? 0 : entity.getSystemScore());
        dto.setTeacherScore(entity.getTeacherScore());
        int currentScore = assignmentProgressSupport.currentScore(entity);
        dto.setCurrentScore(currentScore);
        dto.setAccuracy(entity.getAccuracy());
        dto.setFluency(entity.getFluency());
        dto.setCompletion(entity.getCompletion());
        dto.setSubmittedAt(entity.getSubmittedAt());
        dto.setPassed(currentScore >= scoreLine);
        dto.setReport(parseReportJson(entity.getReportJson()));
        return dto;
    }

    private SpeechReportDTO parseReportJson(String reportJson) {
        if (reportJson == null || reportJson.isBlank()) {
            return null;
        }
        try {
            return JSON.parseObject(reportJson, SpeechReportDTO.class);
        }
        catch (RuntimeException e) {
            return null;
        }
    }

    private void fillSectionProgress(AssignmentRecordingResultDTO result, AssignmentEntity assignment,
                                     AssignmentSectionEntity section, Long userId) {
        int required = assignmentProgressSupport.readValidCount(assignment);
        int valid = assignmentProgressSupport.readValidCountForSection(assignment, userId, section.getId());
        boolean recitePassed = assignmentProgressSupport.recitePassedSections(assignment, userId)
                .contains(section.getId());
        result.setReadValidCount(valid);
        result.setReadRequiredCount(required);
        result.setReadCompleted(isReadEnabled(section) && valid >= required);
        result.setRecitePassed(isReciteEnabled(section) && recitePassed);
    }

    private void fillSectionProgress(AssignmentSectionRecordingsDTO result, AssignmentEntity assignment,
                                     AssignmentSectionEntity section, Long userId) {
        int required = assignmentProgressSupport.readValidCount(assignment);
        int valid = assignmentProgressSupport.readValidCountForSection(assignment, userId, section.getId());
        boolean recitePassed = assignmentProgressSupport.recitePassedSections(assignment, userId)
                .contains(section.getId());
        result.setReadValidCount(valid);
        result.setReadRequiredCount(required);
        result.setReadCompleted(isReadEnabled(section) && valid >= required);
        result.setRecitePassed(isReciteEnabled(section) && recitePassed);
    }

    private AssignmentOtherDTO toOtherDto(AssignmentEntity assignment, Long userId, LocalDateTime now) {
        AssignmentOtherDTO dto = new AssignmentOtherDTO();
        dto.setAssignmentId(assignment.getId());
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignment.getId(), userId);
        if (other == null) {
            dto.setStatus(OTHER_STATUS_NONE);
            dto.setNote("");
        }
        else {
            dto.setStatus(other.getStatus() == null ? OTHER_STATUS_NONE : other.getStatus());
            dto.setNote(nullToEmpty(other.getNote()));
            dto.setManualScore(other.getManualScore());
            dto.setSubmittedAt(other.getSubmittedAt());
            dto.setGradedAt(other.getGradedAt());
            for (AssignmentOtherFileEntity file : assignmentOtherFileDb.queryByOther(other.getId())) {
                dto.getFiles().add(toOtherFileDto(file));
            }
        }
        dto.setDeadlinePassed(assignment.getDueAt() != null && now.isAfter(assignment.getDueAt()));
        dto.setCanModify(assignment.getDueAt() == null || !now.isAfter(assignment.getDueAt()));
        return dto;
    }

    private AssignmentOtherFileDTO toOtherFileDto(AssignmentOtherFileEntity file) {
        AssignmentOtherFileDTO dto = new AssignmentOtherFileDTO();
        dto.setId(file.getId());
        dto.setFileId(file.getFileId());
        dto.setFileName(file.getFileName());
        dto.setContentType(file.getContentType());
        dto.setSize(file.getSize() == null ? 0 : file.getSize());
        dto.setSort(file.getSort() == null ? 0 : file.getSort());
        dto.setUrl(signOrNull(file.getFileId(), file.getContentType()));
        return dto;
    }

    private AssignmentOtherEntity ensureOther(Long assignmentId, Long userId) {
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignmentId, userId);
        if (other != null) {
            return other;
        }
        other = new AssignmentOtherEntity();
        other.setAssignmentId(assignmentId);
        other.setUserId(userId);
        other.setNote("");
        other.setStatus(OTHER_STATUS_NONE);
        assignmentOtherDb.add(other);
        return other;
    }

    /**
     * 已批改的其它作业在修改后回到待批改，并清空批改信息。
     */
    private void resetGradeIfNeeded(AssignmentOtherEntity other) {
        if (!isGraded(other.getStatus())) {
            return;
        }
        other.setStatus(OTHER_STATUS_PENDING);
        assignmentOtherDb.update(other);
        assignmentOtherDb.clearGrade(other.getId());
    }

    private static boolean isGraded(Integer status) {
        return status != null && (status == OTHER_STATUS_PASSED || status == OTHER_STATUS_REJECTED);
    }

    private void requireModifiable(AssignmentEntity assignment, LocalDateTime now) {
        if (assignment.getDueAt() != null && now.isAfter(assignment.getDueAt())) {
            throw AssignmentErrorCode.OTHER_CLOSED.toException();
        }
    }

    /**
     * 校验其它作业附件格式与大小，返回归一化后的 Content-Type。
     */
    private String validateOtherFile(String contentType, Long size) {
        String type = contentType == null ? "" : contentType.trim().toLowerCase(Locale.ROOT);
        if (!OTHER_FILE_CONTENT_TYPES.contains(type) || size == null || size < 1
                || size > OTHER_FILE_MAX_SIZE) {
            throw AssignmentErrorCode.OTHER_FILE_INVALID.toException();
        }
        return type;
    }

    private void requireOtherQuota(Long assignmentId, Long userId) {
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignmentId, userId);
        if (other != null && assignmentOtherFileDb.countByOther(other.getId()) >= OTHER_FILE_LIMIT) {
            throw AssignmentErrorCode.OTHER_FILE_LIMIT.toException();
        }
    }

    private String signOrNull(String fileId, String contentType) {
        if (fileId == null || fileId.isBlank()) {
            return null;
        }
        return fileCoreService.signDownload(fileId, contentType).url();
    }

    private void deleteFileQuietly(String fileId) {
        if (fileId == null || fileId.isBlank()) {
            return;
        }
        try {
            fileCoreService.delete(fileId);
        }
        catch (RuntimeException e) {
            log.warn("删除其它作业附件失败，fileId={}", fileId, e);
        }
    }

    private static boolean isReadEnabled(AssignmentSectionEntity section) {
        return section.getReadEnabled() != null && section.getReadEnabled() == 1;
    }

    private static boolean isReciteEnabled(AssignmentSectionEntity section) {
        return section.getReciteEnabled() != null && section.getReciteEnabled() == 1;
    }

    private static int intValue(Integer value) {
        return value == null ? 0 : value;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
