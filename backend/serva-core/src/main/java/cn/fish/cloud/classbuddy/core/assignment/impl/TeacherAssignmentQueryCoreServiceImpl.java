package cn.fish.cloud.classbuddy.core.assignment.impl;

import cn.fish.cloud.classbuddy.core.assignment.TeacherAssignmentQueryCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherFileDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentRecordingDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentStudentDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentStudentListDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.ClassAssignmentSummaryDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.MemberAssignmentStatusDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.OtherReportDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.OtherReportRowDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.OtherReportTagDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.TeacherAssignmentSectionDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.TeacherAssignmentStudentDTO;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentAccessSupport;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentProgressSupport;
import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.errorcode.ClassErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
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
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 教师班级作业查询与批改核心服务实现。
 *
 * <p>权限统一走 {@link AssignmentAccessSupport#requireClassTeacher}；作业必须仍以路径班级为目标班级；
 * 学生必须是该班当前已加入成员。读/背进度与待完成状态复用 {@link AssignmentProgressSupport}，
 * 老师改总分后无需回写缓存，下一次查询即时生效。</p>
 */
@Service
@RequiredArgsConstructor
public class TeacherAssignmentQueryCoreServiceImpl implements TeacherAssignmentQueryCoreService {

    /** 其它作业状态：未提交 */
    private static final int OTHER_STATUS_NONE = 0;

    /** 其它作业状态：待批改 */
    private static final int OTHER_STATUS_PENDING = 1;

    /** 其它作业状态：通过 */
    private static final int OTHER_STATUS_PASSED = 2;

    /** 其它作业状态：不通过 */
    private static final int OTHER_STATUS_REJECTED = 3;

    private final ClassMemberDb classMemberDb;

    private final AssignmentDb assignmentDb;

    private final AssignmentClassDb assignmentClassDb;

    private final AssignmentSectionDb assignmentSectionDb;

    private final AssignmentRecordingDb assignmentRecordingDb;

    private final AssignmentOtherDb assignmentOtherDb;

    private final AssignmentOtherFileDb assignmentOtherFileDb;

    private final AssignmentTagDb assignmentTagDb;

    private final AssignmentAccessSupport assignmentAccessSupport;

    private final AssignmentProgressSupport assignmentProgressSupport;

    private final FileCoreService fileCoreService;

    private final Clock clock;

    @Override
    public List<ClassAssignmentSummaryDTO> classAssignments(Long teacherId, Long classId) {
        assignmentAccessSupport.requireClassTeacher(teacherId, classId);
        List<AssignmentEntity> assignments = sortByPublishedDesc(targetAssignments(classId));
        if (assignments.isEmpty()) {
            return List.of();
        }
        List<ClassMemberEntity> students = joinedMembers(classId);
        Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment =
                groupSections(assignmentSectionDb.queryByAssignments(assignmentIds(assignments)));
        List<ClassAssignmentSummaryDTO> result = new ArrayList<>(assignments.size());
        for (AssignmentEntity assignment : assignments) {
            List<AssignmentSectionEntity> sections = sectionsByAssignment.getOrDefault(assignment.getId(),
                    List.of());
            Map<Long, Integer> otherStatusByUser = otherStatusByUser(assignment.getId());
            Set<Long> lessonIds = new LinkedHashSet<>();
            int readSectionCount = 0;
            int reciteSectionCount = 0;
            for (AssignmentSectionEntity section : sections) {
                if (section == null) {
                    continue;
                }
                if (section.getSourceLessonId() != null) {
                    lessonIds.add(section.getSourceLessonId());
                }
                if (isReadEnabled(section)) {
                    readSectionCount++;
                }
                if (isReciteEnabled(section)) {
                    reciteSectionCount++;
                }
            }
            int readCompletedCount = 0;
            int reciteCompletedCount = 0;
            int otherSubmittedCount = 0;
            int otherGradedCount = 0;
            int otherPassedCount = 0;
            for (ClassMemberEntity student : students) {
                Long userId = student.getUserId();
                if (userId == null) {
                    continue;
                }
                ProgressSnapshot progress = progressOf(assignment, sections, userId);
                if (progress.readCompleted()) {
                    readCompletedCount++;
                }
                if (progress.reciteCompleted()) {
                    reciteCompletedCount++;
                }
                int otherStatus = otherStatusByUser.getOrDefault(userId, OTHER_STATUS_NONE);
                if (otherStatus != OTHER_STATUS_NONE) {
                    otherSubmittedCount++;
                }
                if (isGraded(otherStatus)) {
                    otherGradedCount++;
                }
                if (otherStatus == OTHER_STATUS_PASSED) {
                    otherPassedCount++;
                }
            }
            ClassAssignmentSummaryDTO dto = new ClassAssignmentSummaryDTO();
            dto.setId(assignment.getId());
            dto.setTitle(assignment.getTitle());
            dto.setPublishedAt(assignment.getPublishedAt());
            dto.setDueAt(assignment.getDueAt());
            dto.setLessonCount(lessonIds.size());
            dto.setSectionCount(sections.size());
            dto.setReadSectionCount(readSectionCount);
            dto.setReciteSectionCount(reciteSectionCount);
            dto.setStudentCount(students.size());
            dto.setReadCompletedCount(readCompletedCount);
            dto.setReciteCompletedCount(reciteCompletedCount);
            dto.setOtherSubmittedCount(otherSubmittedCount);
            dto.setOtherGradedCount(otherGradedCount);
            dto.setOtherPassedCount(otherPassedCount);
            dto.setTags(tagsOf(assignment.getId()));
            result.add(dto);
        }
        return result;
    }

    @Override
    public AssignmentStudentListDTO assignmentStudents(Long teacherId, Long classId, Long assignmentId) {
        ClassEntity clazz = assignmentAccessSupport.requireClassTeacher(teacherId, classId);
        AssignmentEntity assignment = requireAssignmentInClass(classId, assignmentId);
        List<AssignmentSectionEntity> sections = sectionsOfAssignment(assignment.getId());
        List<ClassMemberEntity> students = joinedMembers(classId);
        Map<Long, AssignmentOtherEntity> otherByUser = othersByUser(assignment.getId());
        int readSectionTotal = 0;
        int reciteSectionTotal = 0;
        for (AssignmentSectionEntity section : sections) {
            if (isReadEnabled(section)) {
                readSectionTotal++;
            }
            if (isReciteEnabled(section)) {
                reciteSectionTotal++;
            }
        }
        AssignmentStudentListDTO dto = new AssignmentStudentListDTO();
        dto.setAssignmentId(assignment.getId());
        dto.setTitle(assignment.getTitle());
        dto.setClassId(clazz.getId());
        dto.setClassName(clazz.getName());
        dto.setPublishedAt(assignment.getPublishedAt());
        dto.setDueAt(assignment.getDueAt());
        dto.setReadScoreLine(assignmentProgressSupport.readScoreLine(assignment));
        dto.setReadValidCount(assignmentProgressSupport.readValidCount(assignment));
        dto.setReciteScoreLine(assignmentProgressSupport.reciteScoreLine(assignment));
        dto.setTags(tagsOf(assignment.getId()));
        for (ClassMemberEntity student : students) {
            AssignmentStudentDTO item = new AssignmentStudentDTO();
            item.setUserId(student.getUserId());
            item.setMemberId(student.getId());
            item.setDisplayName(student.getDisplayName());
            item.setJoined(true);
            item.setReadSectionTotal(readSectionTotal);
            item.setReciteSectionTotal(reciteSectionTotal);
            AssignmentOtherEntity other = student.getUserId() == null ? null
                    : otherByUser.get(student.getUserId());
            int otherStatus = otherStatus(other);
            item.setOtherStatus(otherStatus);
            item.setManualScore(other == null ? null : other.getManualScore());
            if (student.getUserId() == null) {
                item.setPending(true);
                dto.getStudents().add(item);
                continue;
            }
            ProgressSnapshot progress = progressOf(assignment, sections, student.getUserId());
            item.setReadSectionDone(progress.readDone());
            item.setReciteSectionDone(progress.reciteDone());
            item.setPending(!progress.readCompleted() || !progress.reciteCompleted()
                    || otherStatus == OTHER_STATUS_NONE);
            dto.getStudents().add(item);
        }
        return dto;
    }

    @Override
    public TeacherAssignmentStudentDTO assignmentStudentDetail(Long teacherId, Long classId, Long assignmentId,
                                                               Long userId) {
        ClassEntity clazz = assignmentAccessSupport.requireClassTeacher(teacherId, classId);
        AssignmentEntity assignment = requireAssignmentInClass(classId, assignmentId);
        ClassMemberEntity member = requireJoinedMember(classId, userId);
        List<AssignmentSectionEntity> sections = sectionsOfAssignment(assignment.getId());
        Map<Long, Integer> readCounts = assignmentProgressSupport.readValidCounts(assignment, userId);
        Set<Long> recitePassed = assignmentProgressSupport.recitePassedSections(assignment, userId);
        int readRequired = assignmentProgressSupport.readValidCount(assignment);
        Map<Long, List<AssignmentRecordingEntity>> recordingsBySection =
                recordingsBySection(safeList(assignmentRecordingDb.queryByAssignmentAndUser(assignment.getId(),
                        userId)));
        TeacherAssignmentStudentDTO dto = new TeacherAssignmentStudentDTO();
        dto.setAssignmentId(assignment.getId());
        dto.setTitle(assignment.getTitle());
        dto.setClassId(clazz.getId());
        dto.setClassName(clazz.getName());
        dto.setUserId(member.getUserId());
        dto.setMemberId(member.getId());
        dto.setDisplayName(member.getDisplayName());
        for (AssignmentSectionEntity section : sections) {
            TeacherAssignmentSectionDTO item = new TeacherAssignmentSectionDTO();
            item.setId(section.getId());
            item.setPageNo(section.getPageNo() == null ? 0 : section.getPageNo());
            item.setSectionCode(section.getSectionCode());
            item.setSectionTitle(section.getSectionTitle());
            item.setReadEnabled(isReadEnabled(section));
            item.setReciteEnabled(isReciteEnabled(section));
            item.setReadRequiredCount(readRequired);
            int valid = readCounts.getOrDefault(section.getId(), 0);
            item.setReadValidCount(valid);
            item.setReadCompleted(isReadEnabled(section) && valid >= readRequired);
            item.setRecitePassed(isReciteEnabled(section) && recitePassed.contains(section.getId()));
            for (AssignmentRecordingEntity recording : recordingsBySection.getOrDefault(section.getId(), List.of())) {
                item.getRecordings().add(toRecordingDto(assignment, recording));
            }
            dto.getSections().add(item);
        }
        dto.setOther(toOtherDto(assignment, userId, LocalDateTime.now(clock)));
        return dto;
    }

    @Override
    public AssignmentRecordingDTO updateRecordingScore(Long teacherId, Long classId, Long assignmentId,
                                                       Long recordingId, Integer score) {
        assignmentAccessSupport.requireClassTeacher(teacherId, classId);
        AssignmentEntity assignment = requireAssignmentInClass(classId, assignmentId);
        if (score == null || score < 0 || score > 100) {
            throw AssignmentErrorCode.SCORE_INVALID.toException();
        }
        AssignmentRecordingEntity recording = recordingId == null ? null
                : assignmentRecordingDb.queryById(recordingId);
        if (recording == null || !assignment.getId().equals(recording.getAssignmentId())
                || !sectionBelongsToAssignment(assignment.getId(), recording.getSectionId())) {
            throw AssignmentErrorCode.RECORDING_NOT_FOUND.toException();
        }
        recording.setTeacherScore(score);
        if (assignmentRecordingDb.update(recording) == 0) {
            throw AssignmentErrorCode.RECORDING_NOT_FOUND.toException();
        }
        return toRecordingDto(assignment, recording);
    }

    @Override
    public AssignmentOtherDTO gradeOther(Long teacherId, Long classId, Long assignmentId, Long userId,
                                         Boolean passed, Integer score) {
        assignmentAccessSupport.requireClassTeacher(teacherId, classId);
        AssignmentEntity assignment = requireAssignmentInClass(classId, assignmentId);
        requireJoinedMember(classId, userId);
        if (passed == null || (score != null && (score < 0 || score > 100))) {
            throw AssignmentErrorCode.GRADE_INVALID.toException();
        }
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignment.getId(), userId);
        if (other == null || other.getStatus() == null || other.getStatus() == OTHER_STATUS_NONE) {
            throw AssignmentErrorCode.OTHER_NOT_SUBMITTED.toException();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (score == null) {
            assignmentOtherDb.clearGrade(other.getId());
        }
        other.setStatus(passed ? OTHER_STATUS_PASSED : OTHER_STATUS_REJECTED);
        other.setManualScore(score);
        other.setGradedAt(now);
        other.setGradedBy(teacherId);
        if (assignmentOtherDb.update(other) == 0) {
            throw AssignmentErrorCode.OTHER_NOT_SUBMITTED.toException();
        }
        return toOtherDto(assignment, userId, now);
    }

    @Override
    public OtherReportDTO otherReport(Long teacherId, Long classId, Long assignmentId, List<String> tags,
                                      LocalDate from, LocalDate to) {
        assignmentAccessSupport.requireClassTeacher(teacherId, classId);
        AssignmentEntity assignment = requireAssignmentInClass(classId, assignmentId);
        List<String> assignmentTags = tagsOf(assignment.getId());
        List<String> requestedTags = normalizeTags(tags);
        List<String> selectedTags = selectTags(assignmentTags, requestedTags);
        OtherReportDTO report = new OtherReportDTO();
        if (!requestedTags.isEmpty() && selectedTags.isEmpty()) {
            return report;
        }
        List<ClassMemberEntity> students = joinedMembers(classId);
        Map<Long, AssignmentOtherEntity> otherByUser = othersByUser(assignment.getId());
        List<Integer> manualScores = new ArrayList<>();
        for (ClassMemberEntity student : students) {
            AssignmentOtherEntity other = student.getUserId() == null ? null
                    : otherByUser.get(student.getUserId());
            int status = otherStatus(other);
            Integer manualScore = other == null ? null : other.getManualScore();
            LocalDateTime submittedAt = other == null ? null : other.getSubmittedAt();
            if (!matchesDateRange(submittedAt, from, to)) {
                status = OTHER_STATUS_NONE;
                manualScore = null;
                submittedAt = null;
            }
            OtherReportRowDTO row = new OtherReportRowDTO();
            row.setUserId(student.getUserId());
            row.setDisplayName(student.getDisplayName());
            row.setStatus(status);
            row.setManualScore(manualScore);
            row.setSubmittedAt(submittedAt);
            report.getRows().add(row);
            if (status != OTHER_STATUS_NONE) {
                report.setSubmittedCount(report.getSubmittedCount() + 1);
                if (status == OTHER_STATUS_PASSED) {
                    report.setPassedCount(report.getPassedCount() + 1);
                }
                if (status == OTHER_STATUS_REJECTED) {
                    report.setFailedCount(report.getFailedCount() + 1);
                }
                if (status == OTHER_STATUS_PENDING) {
                    report.setUngradedCount(report.getUngradedCount() + 1);
                }
                if (manualScore != null) {
                    manualScores.add(manualScore);
                }
            }
        }
        report.setStudentCount(students.size());
        if (!manualScores.isEmpty()) {
            double total = 0;
            for (Integer score : manualScores) {
                total += score;
            }
            report.setAverageScore(total / manualScores.size());
        }
        for (String tag : selectedTags) {
            OtherReportTagDTO tagDto = new OtherReportTagDTO();
            tagDto.setName(tag);
            tagDto.setCount(report.getSubmittedCount());
            report.getTags().add(tagDto);
        }
        return report;
    }

    @Override
    public List<MemberAssignmentStatusDTO> memberAssignments(Long teacherId, Long classId, Long memberId) {
        assignmentAccessSupport.requireClassTeacher(teacherId, classId);
        ClassMemberEntity member = memberId == null ? null : classMemberDb.queryById(memberId);
        if (member == null || !classId.equals(member.getClassId())
                || member.getJoined() == null || member.getJoined() != 1
                || member.getUserId() == null) {
            throw ClassErrorCode.MEMBER_NOT_FOUND.toException();
        }
        Long userId = member.getUserId();
        List<AssignmentEntity> assignments = sortByPublishedDesc(targetAssignments(classId).stream()
                .filter(assignment -> isVisible(assignment, member))
                .toList());
        if (assignments.isEmpty()) {
            return List.of();
        }
        Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment =
                groupSections(assignmentSectionDb.queryByAssignments(assignmentIds(assignments)));
        Map<Long, AssignmentOtherEntity> otherByAssignment = new HashMap<>();
        for (AssignmentOtherEntity other : safeList(assignmentOtherDb.queryByAssignmentsAndUser(
                assignmentIds(assignments), userId))) {
            if (other != null && other.getAssignmentId() != null) {
                otherByAssignment.put(other.getAssignmentId(), other);
            }
        }
        List<MemberAssignmentStatusDTO> result = new ArrayList<>(assignments.size());
        for (AssignmentEntity assignment : assignments) {
            List<AssignmentSectionEntity> sections = sectionsByAssignment.getOrDefault(assignment.getId(),
                    List.of());
            ProgressSnapshot progress = progressOf(assignment, sections, userId);
            AssignmentOtherEntity other = otherByAssignment.get(assignment.getId());
            int otherStatus = otherStatus(other);
            MemberAssignmentStatusDTO dto = new MemberAssignmentStatusDTO();
            dto.setAssignmentId(assignment.getId());
            dto.setTitle(assignment.getTitle());
            dto.setPublishedAt(assignment.getPublishedAt());
            dto.setDueAt(assignment.getDueAt());
            dto.setReadSectionTotal(progress.readTotal());
            dto.setReadSectionDone(progress.readDone());
            dto.setReciteSectionTotal(progress.reciteTotal());
            dto.setReciteSectionDone(progress.reciteDone());
            dto.setOtherStatus(otherStatus);
            dto.setManualScore(other == null ? null : other.getManualScore());
            dto.setPending(!progress.readCompleted() || !progress.reciteCompleted()
                    || otherStatus == OTHER_STATUS_NONE);
            result.add(dto);
        }
        return result;
    }

    /**
     * 校验作业仍以指定班级为目标班级。
     */
    private AssignmentEntity requireAssignmentInClass(Long classId, Long assignmentId) {
        AssignmentEntity assignment = assignmentAccessSupport.requireAssignment(assignmentId);
        if (assignmentClassDb.queryByAssignmentAndClass(assignment.getId(), classId) == null) {
            throw AssignmentErrorCode.ASSIGNMENT_NOT_FOUND.toException();
        }
        return assignment;
    }

    /**
     * 查询班级已加入且已绑定用户的成员，按姓名排序。
     */
    private List<ClassMemberEntity> joinedMembers(Long classId) {
        List<ClassMemberEntity> members = classMemberDb.queryByClass(classId);
        if (members == null || members.isEmpty()) {
            return List.of();
        }
        return members.stream()
                .filter(member -> member != null && member.getJoined() != null && member.getJoined() == 1)
                .sorted(memberComparator())
                .toList();
    }

    /**
     * 校验学生是该班当前已加入成员。
     */
    private ClassMemberEntity requireJoinedMember(Long classId, Long userId) {
        ClassMemberEntity member = userId == null ? null : classMemberDb.queryByClassAndUser(classId, userId);
        if (member == null || member.getJoined() == null || member.getJoined() != 1) {
            throw ClassErrorCode.MEMBER_NOT_FOUND.toException();
        }
        return member;
    }

    /**
     * 查询班级的目标作业（作业未删除、目标关系未删除）。
     */
    private List<AssignmentEntity> targetAssignments(Long classId) {
        List<AssignmentClassEntity> relations = assignmentClassDb.queryByClass(classId);
        if (relations == null || relations.isEmpty()) {
            return List.of();
        }
        Set<Long> assignmentIds = new LinkedHashSet<>();
        for (AssignmentClassEntity relation : relations) {
            if (relation != null && relation.getAssignmentId() != null) {
                assignmentIds.add(relation.getAssignmentId());
            }
        }
        if (assignmentIds.isEmpty()) {
            return List.of();
        }
        List<AssignmentEntity> assignments = assignmentDb.queryByIds(new ArrayList<>(assignmentIds));
        if (assignments == null || assignments.isEmpty()) {
            return List.of();
        }
        return assignments.stream().filter(assignment -> assignment != null).toList();
    }

    /**
     * 查询作业板块快照，按作业内顺序升序。
     */
    private List<AssignmentSectionEntity> sectionsOfAssignment(Long assignmentId) {
        List<AssignmentSectionEntity> sections = new ArrayList<>(
                safeList(assignmentSectionDb.queryByAssignment(assignmentId)));
        sections.sort(Comparator
                .comparingInt((AssignmentSectionEntity section) -> section.getSort() == null ? 0 : section.getSort())
                .thenComparing(AssignmentSectionEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        return sections;
    }

    /**
     * 计算学生在一次作业下的读/背完成快照。
     */
    private ProgressSnapshot progressOf(AssignmentEntity assignment, List<AssignmentSectionEntity> sections,
                                        Long userId) {
        Map<Long, Integer> readCounts = assignmentProgressSupport.readValidCounts(assignment, userId);
        Set<Long> recitePassed = assignmentProgressSupport.recitePassedSections(assignment, userId);
        int required = assignmentProgressSupport.readValidCount(assignment);
        int readTotal = 0;
        int readDone = 0;
        int reciteTotal = 0;
        int reciteDone = 0;
        for (AssignmentSectionEntity section : sections) {
            if (section == null) {
                continue;
            }
            if (isReadEnabled(section)) {
                readTotal++;
                if (readCounts.getOrDefault(section.getId(), 0) >= required) {
                    readDone++;
                }
            }
            if (isReciteEnabled(section)) {
                reciteTotal++;
                if (recitePassed.contains(section.getId())) {
                    reciteDone++;
                }
            }
        }
        return new ProgressSnapshot(readTotal, readDone, reciteTotal, reciteDone,
                assignmentProgressSupport.readCompleted(assignment, sections, readCounts),
                assignmentProgressSupport.reciteCompleted(assignment, sections, recitePassed));
    }

    /**
     * 作业标签名称列表。
     */
    private List<String> tagsOf(Long assignmentId) {
        List<String> tags = new ArrayList<>();
        for (AssignmentTagEntity tag : safeList(assignmentTagDb.queryByAssignment(assignmentId))) {
            if (tag != null && tag.getName() != null) {
                tags.add(tag.getName());
            }
        }
        return tags;
    }

    /**
     * 其它作业状态按学生索引。
     */
    private Map<Long, Integer> otherStatusByUser(Long assignmentId) {
        Map<Long, Integer> statusByUser = new HashMap<>();
        for (AssignmentOtherEntity other : safeList(assignmentOtherDb.queryByAssignment(assignmentId))) {
            if (other != null && other.getUserId() != null) {
                statusByUser.put(other.getUserId(), otherStatus(other));
            }
        }
        return statusByUser;
    }

    /**
     * 其它作业提交按学生索引。
     */
    private Map<Long, AssignmentOtherEntity> othersByUser(Long assignmentId) {
        Map<Long, AssignmentOtherEntity> otherByUser = new HashMap<>();
        for (AssignmentOtherEntity other : safeList(assignmentOtherDb.queryByAssignment(assignmentId))) {
            if (other != null && other.getUserId() != null) {
                otherByUser.put(other.getUserId(), other);
            }
        }
        return otherByUser;
    }

    /**
     * 录音按板块分组，组内最近提交在前。
     */
    private Map<Long, List<AssignmentRecordingEntity>> recordingsBySection(List<AssignmentRecordingEntity> recordings) {
        Map<Long, List<AssignmentRecordingEntity>> grouped = new HashMap<>();
        for (AssignmentRecordingEntity recording : recordings) {
            if (recording != null && recording.getSectionId() != null) {
                grouped.computeIfAbsent(recording.getSectionId(), key -> new ArrayList<>()).add(recording);
            }
        }
        for (List<AssignmentRecordingEntity> items : grouped.values()) {
            items.sort(recordingComparator());
        }
        return grouped;
    }

    /**
     * 录音实体转业务对象；passed 按录音模式对应分数线判断。
     */
    private AssignmentRecordingDTO toRecordingDto(AssignmentEntity assignment,
                                                  AssignmentRecordingEntity entity) {
        int mode = entity.getMode() == null ? 0 : entity.getMode();
        int scoreLine = mode == AssignmentProgressSupport.MODE_READ
                ? assignmentProgressSupport.readScoreLine(assignment)
                : assignmentProgressSupport.reciteScoreLine(assignment);
        AssignmentRecordingDTO dto = new AssignmentRecordingDTO();
        dto.setId(entity.getId());
        dto.setMode(mode);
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

    /**
     * 其它作业实体转业务对象，并生成附件签名直链。
     */
    private AssignmentOtherDTO toOtherDto(AssignmentEntity assignment, Long userId, LocalDateTime now) {
        AssignmentOtherDTO dto = new AssignmentOtherDTO();
        dto.setAssignmentId(assignment.getId());
        AssignmentOtherEntity other = assignmentOtherDb.queryByAssignmentAndUser(assignment.getId(), userId);
        if (other == null) {
            dto.setStatus(OTHER_STATUS_NONE);
            dto.setNote("");
        }
        else {
            dto.setStatus(otherStatus(other));
            dto.setNote(other.getNote() == null ? "" : other.getNote());
            dto.setManualScore(other.getManualScore());
            dto.setSubmittedAt(other.getSubmittedAt());
            dto.setGradedAt(other.getGradedAt());
            for (AssignmentOtherFileEntity file : safeList(assignmentOtherFileDb.queryByOther(other.getId()))) {
                dto.getFiles().add(toOtherFileDto(file));
            }
        }
        dto.setDeadlinePassed(assignment.getDueAt() != null && now.isAfter(assignment.getDueAt()));
        dto.setCanModify(assignment.getDueAt() == null || !now.isAfter(assignment.getDueAt()));
        return dto;
    }

    /**
     * 其它作业附件转业务对象。
     */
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

    /**
     * 解析录音完整报告；历史记录损坏时返回 null。
     */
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

    /**
     * 判断板块是否属于作业。
     */
    private boolean sectionBelongsToAssignment(Long assignmentId, Long sectionId) {
        if (sectionId == null) {
            return false;
        }
        for (AssignmentSectionEntity section : safeList(assignmentSectionDb.queryByAssignment(assignmentId))) {
            if (section != null && sectionId.equals(section.getId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 标签参数去空白、去重。
     */
    private static List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag == null) {
                continue;
            }
            String text = tag.trim();
            if (!text.isEmpty()) {
                normalized.add(text);
            }
        }
        return new ArrayList<>(normalized);
    }

    /**
     * 标签过滤：请求标签非空时只保留与作业标签的交集；为空表示全部作业标签。
     */
    private static List<String> selectTags(List<String> assignmentTags, List<String> requestedTags) {
        if (requestedTags.isEmpty()) {
            return assignmentTags;
        }
        List<String> selected = new ArrayList<>();
        for (String tag : assignmentTags) {
            if (requestedTags.contains(tag)) {
                selected.add(tag);
            }
        }
        return selected;
    }

    /**
     * 提交时间是否落在日期区间内；未传日期时不过滤，传日期时无提交时间视为不匹配。
     */
    private static boolean matchesDateRange(LocalDateTime submittedAt, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (submittedAt == null) {
            return false;
        }
        if (from != null && submittedAt.isBefore(from.atStartOfDay())) {
            return false;
        }
        return to == null || submittedAt.isBefore(to.plusDays(1).atStartOfDay());
    }

    /**
     * 学生可见：发布时间不早于加入时间。
     */
    private static boolean isVisible(AssignmentEntity assignment, ClassMemberEntity member) {
        return assignment.getPublishedAt() == null || member.getJoinedAt() == null
                || !assignment.getPublishedAt().isBefore(member.getJoinedAt());
    }

    /**
     * 作业按发布时间倒序，其次按 id 倒序。
     */
    private static List<AssignmentEntity> sortByPublishedDesc(List<AssignmentEntity> assignments) {
        List<AssignmentEntity> sorted = new ArrayList<>(assignments);
        sorted.sort(Comparator
                .comparing(AssignmentEntity::getPublishedAt,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(AssignmentEntity::getId,
                        Comparator.nullsLast(Comparator.reverseOrder())));
        return sorted;
    }

    /**
     * 成员按姓名排序键、显示姓名、id 升序。
     */
    private static Comparator<ClassMemberEntity> memberComparator() {
        return Comparator
                .comparing(ClassMemberEntity::getNameSort,
                        Comparator.nullsLast(String::compareToIgnoreCase))
                .thenComparing(ClassMemberEntity::getDisplayName,
                        Comparator.nullsLast(String::compareToIgnoreCase))
                .thenComparing(ClassMemberEntity::getId, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    /**
     * 录音最近提交在前。
     */
    private static Comparator<AssignmentRecordingEntity> recordingComparator() {
        return Comparator
                .comparing(AssignmentRecordingEntity::getSubmittedAt,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(AssignmentRecordingEntity::getId,
                        Comparator.nullsLast(Comparator.reverseOrder()));
    }

    /**
     * 作业 id 列表。
     */
    private static List<Long> assignmentIds(List<AssignmentEntity> assignments) {
        List<Long> ids = new ArrayList<>(assignments.size());
        for (AssignmentEntity assignment : assignments) {
            if (assignment != null && assignment.getId() != null) {
                ids.add(assignment.getId());
            }
        }
        return ids;
    }

    /**
     * 按作业分组板块，组内按作业内顺序升序。
     */
    private static Map<Long, List<AssignmentSectionEntity>> groupSections(List<AssignmentSectionEntity> sections) {
        Map<Long, List<AssignmentSectionEntity>> grouped = new HashMap<>();
        if (sections == null) {
            return grouped;
        }
        for (AssignmentSectionEntity section : sections) {
            if (section != null && section.getAssignmentId() != null) {
                grouped.computeIfAbsent(section.getAssignmentId(), key -> new ArrayList<>()).add(section);
            }
        }
        for (List<AssignmentSectionEntity> items : grouped.values()) {
            items.sort(Comparator
                    .comparingInt((AssignmentSectionEntity section) -> section.getSort() == null
                            ? 0 : section.getSort())
                    .thenComparing(AssignmentSectionEntity::getId,
                            Comparator.nullsLast(Comparator.naturalOrder())));
        }
        return grouped;
    }

    private static int otherStatus(AssignmentOtherEntity other) {
        return other == null || other.getStatus() == null ? OTHER_STATUS_NONE : other.getStatus();
    }

    private static boolean isGraded(int status) {
        return status == OTHER_STATUS_PASSED || status == OTHER_STATUS_REJECTED;
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static boolean isReadEnabled(AssignmentSectionEntity section) {
        return section != null && section.getReadEnabled() != null && section.getReadEnabled() == 1;
    }

    private static boolean isReciteEnabled(AssignmentSectionEntity section) {
        return section != null && section.getReciteEnabled() != null && section.getReciteEnabled() == 1;
    }

    private String signOrNull(String fileId, String contentType) {
        if (fileId == null || fileId.isBlank()) {
            return null;
        }
        return fileCoreService.signDownload(fileId, contentType).url();
    }

    /**
     * 学生在一次作业下的读/背完成快照。
     */
    private record ProgressSnapshot(int readTotal, int readDone, int reciteTotal, int reciteDone,
                                    boolean readCompleted, boolean reciteCompleted) {
    }
}
