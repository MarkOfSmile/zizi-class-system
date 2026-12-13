package cn.fish.cloud.classbuddy.core.summary.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentProgressSupport;
import cn.fish.cloud.classbuddy.core.errorcode.SummaryErrorCode;
import cn.fish.cloud.classbuddy.core.summary.WeeklySummaryGenerateCoreService;
import cn.fish.cloud.classbuddy.core.summary.config.WeeklySummaryProperties;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryAssignmentSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryCorrectionDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryRowDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentSectionDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentWeekRowDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentWeekSummaryDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekRowEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekSummaryEntity;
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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 周汇总生成核心服务实现：按班级自然周只统计读/背。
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

    private static final String FLAG_UNFINISHED = "UNFINISHED";

    private static final String FLAG_NOT_JOINED = "NOT_JOINED";

    private static final String SNAPSHOT_ASSIGNMENTS = "assignments";

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final AssignmentClassDb assignmentClassDb;

    private final AssignmentDb assignmentDb;

    private final AssignmentSectionDb assignmentSectionDb;

    private final AssignmentProgressSupport assignmentProgressSupport;

    private final AssignmentWeekSummaryDb assignmentWeekSummaryDb;

    private final AssignmentWeekRowDb assignmentWeekRowDb;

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
        List<AssignmentEntity> assignments = weekAssignments(clazz.getId(), weekStart);
        if (assignments.isEmpty()) {
            return false;
        }
        AssignmentWeekSummaryEntity existing =
                assignmentWeekSummaryDb.queryByClassAndWeek(clazz.getId(), weekStart);
        if (existing != null && existing.getStatus() != null && existing.getStatus() == 1) {
            return false;
        }
        Map<Long, List<AssignmentSectionEntity>> sectionsMap = sectionsByAssignment(assignments);
        List<String> lessonNames = collectLessonNames(assignments, sectionsMap);
        List<ClassMemberEntity> members = sortedMembers(classMemberDb.queryByClass(clazz.getId()));
        AssignmentWeekSummaryEntity summary = transactionTemplate.execute(status -> {
            AssignmentWeekSummaryEntity target = existing;
            LocalDateTime now = LocalDateTime.now(summaryClock);
            if (target == null) {
                target = new AssignmentWeekSummaryEntity();
                target.setClassId(clazz.getId());
                target.setWeekStart(weekStart);
                target.setWeekEnd(weekStart.plusDays(6));
                target.setStatus(finalize ? 1 : 0);
                target.setLessonNames(JSON.toJSONString(lessonNames));
                target.setGeneratedAt(now);
                if (finalize) {
                    target.setFinalizedAt(now);
                }
                assignmentWeekSummaryDb.add(target);
            }
            else {
                target.setLessonNames(JSON.toJSONString(lessonNames));
                target.setStatus(finalize ? 1 : 0);
                if (finalize) {
                    target.setFinalizedAt(now);
                }
                assignmentWeekSummaryDb.update(target);
            }
            assignmentWeekRowDb.removeBySummary(target.getId());
            List<AssignmentWeekRowEntity> rows = new ArrayList<>(members.size());
            int sortOrder = 1;
            for (ClassMemberEntity member : members) {
                RowComputation computation = computeRow(assignments, sectionsMap, member);
                AssignmentWeekRowEntity row = new AssignmentWeekRowEntity();
                row.setSummaryId(target.getId());
                row.setMemberId(member.getId());
                row.setDisplayName(member.getDisplayName());
                row.setNameSort(member.getNameSort());
                row.setReadStatus(computation.row().getReadStatus());
                row.setReciteStatus(computation.row().getReciteStatus());
                row.setCorrections(computation.row().getCorrections().isEmpty() ? null
                        : JSON.toJSONString(computation.row().getCorrections()));
                row.setDetailSnapshot(JSON.toJSONString(Map.of(SNAPSHOT_ASSIGNMENTS, computation.assignments())));
                row.setSortOrder(sortOrder++);
                rows.add(row);
            }
            assignmentWeekRowDb.addBatch(rows);
            return target;
        });
        return summary != null;
    }

    /**
     * 本周发布的作业：按发布时间与 id 升序。
     */
    private List<AssignmentEntity> weekAssignments(Long classId, LocalDate weekStart) {
        List<Long> assignmentIds = assignmentClassDb.queryByClass(classId).stream()
                .map(AssignmentClassEntity::getAssignmentId)
                .distinct()
                .toList();
        if (assignmentIds.isEmpty()) {
            return List.of();
        }
        LocalDateTime start = weekStart.atStartOfDay();
        LocalDateTime end = weekStart.plusDays(7).atStartOfDay();
        return assignmentDb.queryByIds(assignmentIds).stream()
                .filter(assignment -> assignment.getPublishedAt() != null
                        && !assignment.getPublishedAt().isBefore(start)
                        && assignment.getPublishedAt().isBefore(end))
                .sorted(Comparator.comparing(AssignmentEntity::getPublishedAt)
                        .thenComparing(AssignmentEntity::getId))
                .toList();
    }

    /**
     * 作业板块按作业 id 分组；分组内保持作业内顺序。
     */
    private Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment(List<AssignmentEntity> assignments) {
        List<Long> assignmentIds = assignments.stream().map(AssignmentEntity::getId).toList();
        Map<Long, List<AssignmentSectionEntity>> sectionsMap = new HashMap<>();
        for (AssignmentSectionEntity section : assignmentSectionDb.queryByAssignments(assignmentIds)) {
            if (section == null || section.getAssignmentId() == null) {
                continue;
            }
            sectionsMap.computeIfAbsent(section.getAssignmentId(), key -> new ArrayList<>()).add(section);
        }
        return sectionsMap;
    }

    /**
     * 本周课文名称去重，保持作业/板块顺序。
     */
    private List<String> collectLessonNames(List<AssignmentEntity> assignments,
                                            Map<Long, List<AssignmentSectionEntity>> sectionsMap) {
        Set<String> names = new LinkedHashSet<>();
        for (AssignmentEntity assignment : assignments) {
            for (AssignmentSectionEntity section : sectionsMap.getOrDefault(assignment.getId(), List.of())) {
                if (section.getLessonTitle() != null && !section.getLessonTitle().isBlank()) {
                    names.add(section.getLessonTitle());
                }
            }
        }
        return new ArrayList<>(names);
    }

    /**
     * 成员按姓名排序键、显示姓名、id 升序插入。
     */
    private List<ClassMemberEntity> sortedMembers(List<ClassMemberEntity> members) {
        List<ClassMemberEntity> sorted = new ArrayList<>(members == null ? List.of() : members);
        sorted.sort(Comparator
                .comparing(ClassMemberEntity::getNameSort, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ClassMemberEntity::getDisplayName, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ClassMemberEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        return sorted;
    }

    /**
     * 计算单个成员的读/背汇总行与作业快照。
     */
    private RowComputation computeRow(List<AssignmentEntity> assignments,
                                      Map<Long, List<AssignmentSectionEntity>> sectionsMap,
                                      ClassMemberEntity member) {
        SummaryRowDTO row = new SummaryRowDTO();
        row.setMemberId(member.getId());
        row.setDisplayName(member.getDisplayName());
        row.setListenStatus(STATUS_NONE);
        List<SummaryAssignmentSnapshotDTO> snapshots = new ArrayList<>();
        boolean joined = member.getJoined() != null && member.getJoined() == 1 && member.getUserId() != null;
        if (!joined) {
            row.setReadStatus(STATUS_FAILED);
            row.setReciteStatus(STATUS_FAILED);
            row.setCorrections(new ArrayList<>(List.of(SummaryCorrectionDTO.flag(FLAG_NOT_JOINED))));
            return new RowComputation(row, snapshots);
        }
        boolean readHasContent = false;
        boolean readAllPassed = true;
        boolean reciteHasContent = false;
        boolean reciteAllPassed = true;
        for (AssignmentEntity assignment : assignments) {
            if (member.getJoinedAt() != null && assignment.getPublishedAt().isBefore(member.getJoinedAt())) {
                continue;
            }
            List<AssignmentSectionEntity> sections = sectionsMap.getOrDefault(assignment.getId(), List.of());
            AssignmentProgress progress = progressOf(assignment, sections, member.getUserId());
            if (progress.readTotal() > 0) {
                readHasContent = true;
                if (progress.readStatus() != STATUS_PASSED) {
                    readAllPassed = false;
                }
            }
            if (progress.reciteTotal() > 0) {
                reciteHasContent = true;
                if (progress.reciteStatus() != STATUS_PASSED) {
                    reciteAllPassed = false;
                }
            }
            SummaryAssignmentSnapshotDTO snapshot = new SummaryAssignmentSnapshotDTO();
            snapshot.setAssignmentId(assignment.getId());
            snapshot.setTitle(assignment.getTitle());
            snapshot.setReadStatus(progress.readStatus());
            snapshot.setReciteStatus(progress.reciteStatus());
            snapshot.setReadDone(progress.readDone());
            snapshot.setReadTotal(progress.readTotal());
            snapshot.setReciteDone(progress.reciteDone());
            snapshot.setReciteTotal(progress.reciteTotal());
            snapshots.add(snapshot);
        }
        row.setReadStatus(!readHasContent ? STATUS_NONE : readAllPassed ? STATUS_PASSED : STATUS_FAILED);
        row.setReciteStatus(!reciteHasContent ? STATUS_NONE : reciteAllPassed ? STATUS_PASSED : STATUS_FAILED);
        List<SummaryCorrectionDTO> corrections = new ArrayList<>();
        if (row.getReadStatus() == STATUS_FAILED || row.getReciteStatus() == STATUS_FAILED) {
            corrections.add(SummaryCorrectionDTO.flag(FLAG_UNFINISHED));
        }
        row.setCorrections(corrections);
        return new RowComputation(row, snapshots);
    }

    /**
     * 计算学生在一次作业下的读/背板块完成情况。
     */
    private AssignmentProgress progressOf(AssignmentEntity assignment, List<AssignmentSectionEntity> sections,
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
        int readStatus = readTotal == 0 ? STATUS_NONE : readDone == readTotal ? STATUS_PASSED : STATUS_FAILED;
        int reciteStatus = reciteTotal == 0 ? STATUS_NONE
                : reciteDone == reciteTotal ? STATUS_PASSED : STATUS_FAILED;
        return new AssignmentProgress(readStatus, reciteStatus, readDone, readTotal, reciteDone, reciteTotal);
    }

    private static boolean isReadEnabled(AssignmentSectionEntity section) {
        return section.getReadEnabled() != null && section.getReadEnabled() == 1;
    }

    private static boolean isReciteEnabled(AssignmentSectionEntity section) {
        return section.getReciteEnabled() != null && section.getReciteEnabled() == 1;
    }

    /**
     * 单行计算结果。
     */
    private record RowComputation(SummaryRowDTO row, List<SummaryAssignmentSnapshotDTO> assignments) {
    }

    /**
     * 单次作业读/背完成情况。
     */
    private record AssignmentProgress(int readStatus, int reciteStatus, int readDone, int readTotal,
                                      int reciteDone, int reciteTotal) {
    }
}
