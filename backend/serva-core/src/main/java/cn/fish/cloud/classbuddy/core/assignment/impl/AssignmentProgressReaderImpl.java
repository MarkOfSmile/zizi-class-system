package cn.fish.cloud.classbuddy.core.assignment.impl;

import cn.fish.cloud.classbuddy.core.assignment.AssignmentProgressReader;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentClassStatsDTO;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentProgressSupport;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentSectionDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 班级作业进度读取器实现。
 *
 * <p>直接依赖新作业表与 {@link AssignmentProgressSupport} 实时聚合，不读写旧作业表；
 * 学生只统计目标班级中已加入的成员。</p>
 */
@Service
@RequiredArgsConstructor
public class AssignmentProgressReaderImpl implements AssignmentProgressReader {

    private final ClassMemberDb classMemberDb;

    private final AssignmentClassDb assignmentClassDb;

    private final AssignmentDb assignmentDb;

    private final AssignmentSectionDb assignmentSectionDb;

    private final AssignmentProgressSupport assignmentProgressSupport;

    @Override
    public boolean hasPending(Long userId, Long classId) {
        ClassMemberEntity member = joinedMember(userId, classId);
        if (member == null) {
            return false;
        }
        List<AssignmentEntity> assignments = visibleAssignments(classId, member);
        if (assignments.isEmpty()) {
            return false;
        }
        Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment =
                groupSections(assignmentSectionDb.queryByAssignments(assignmentIds(assignments)));
        for (AssignmentEntity assignment : assignments) {
            List<AssignmentSectionEntity> sections = sectionsByAssignment.getOrDefault(assignment.getId(), List.of());
            if (assignmentProgressSupport.isPending(assignment, sections, userId)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public long countPending(Long userId, Long classId) {
        ClassMemberEntity member = joinedMember(userId, classId);
        if (member == null) {
            return 0;
        }
        List<AssignmentEntity> assignments = visibleAssignments(classId, member);
        if (assignments.isEmpty()) {
            return 0;
        }
        Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment =
                groupSections(assignmentSectionDb.queryByAssignments(assignmentIds(assignments)));
        long pending = 0;
        for (AssignmentEntity assignment : assignments) {
            List<AssignmentSectionEntity> sections = sectionsByAssignment.getOrDefault(assignment.getId(), List.of());
            if (assignmentProgressSupport.isPending(assignment, sections, userId)) {
                pending++;
            }
        }
        return pending;
    }

    @Override
    public AssignmentClassStatsDTO classStats(Long classId) {
        AssignmentClassStatsDTO stats = new AssignmentClassStatsDTO();
        if (classId == null) {
            return stats;
        }
        List<AssignmentEntity> assignments = targetAssignments(classId);
        stats.setAssignmentCount(assignments.size());
        stats.setLatestAssignmentAt(latestPublishedAt(assignments));
        List<ClassMemberEntity> members = joinedMembers(classId);
        if (assignments.isEmpty() || members.isEmpty()) {
            return stats;
        }
        Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment =
                groupSections(assignmentSectionDb.queryByAssignments(assignmentIds(assignments)));
        long pendingStudents = 0;
        for (ClassMemberEntity member : members) {
            if (hasPendingAmong(assignments, sectionsByAssignment, member)) {
                pendingStudents++;
            }
        }
        stats.setPendingCount(pendingStudents);
        return stats;
    }

    /**
     * 判断学生在本班可见作业中是否至少有一项待完成。
     */
    private boolean hasPendingAmong(List<AssignmentEntity> assignments,
                                    Map<Long, List<AssignmentSectionEntity>> sectionsByAssignment,
                                    ClassMemberEntity member) {
        if (member.getUserId() == null) {
            return false;
        }
        for (AssignmentEntity assignment : assignments) {
            if (!isVisible(assignment, member)) {
                continue;
            }
            List<AssignmentSectionEntity> sections = sectionsByAssignment.getOrDefault(assignment.getId(), List.of());
            if (assignmentProgressSupport.isPending(assignment, sections, member.getUserId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 查询学生对某班可见的作业：目标班级包含本班，且发布时间不早于加入时间。
     */
    private List<AssignmentEntity> visibleAssignments(Long classId, ClassMemberEntity member) {
        List<AssignmentEntity> assignments = targetAssignments(classId);
        if (assignments.isEmpty()) {
            return List.of();
        }
        List<AssignmentEntity> visible = new ArrayList<>();
        for (AssignmentEntity assignment : assignments) {
            if (isVisible(assignment, member)) {
                visible.add(assignment);
            }
        }
        return visible;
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
     * 查询班级已加入成员。
     */
    private List<ClassMemberEntity> joinedMembers(Long classId) {
        List<ClassMemberEntity> members = classMemberDb.queryByClass(classId);
        if (members == null || members.isEmpty()) {
            return List.of();
        }
        return members.stream()
                .filter(member -> member != null && member.getJoined() != null && member.getJoined() == 1)
                .toList();
    }

    /**
     * 查询学生当前已加入成员关系。
     */
    private ClassMemberEntity joinedMember(Long userId, Long classId) {
        if (userId == null || classId == null) {
            return null;
        }
        ClassMemberEntity member = classMemberDb.queryByClassAndUser(classId, userId);
        if (member == null || member.getJoined() == null || member.getJoined() != 1) {
            return null;
        }
        return member;
    }

    /**
     * 学生可见：发布时间不早于加入时间。
     */
    private static boolean isVisible(AssignmentEntity assignment, ClassMemberEntity member) {
        return assignment.getPublishedAt() == null || member.getJoinedAt() == null
                || !assignment.getPublishedAt().isBefore(member.getJoinedAt());
    }

    /**
     * 取最近一次作业发布时间。
     */
    private static LocalDateTime latestPublishedAt(List<AssignmentEntity> assignments) {
        LocalDateTime latest = null;
        for (AssignmentEntity assignment : assignments) {
            LocalDateTime publishedAt = assignment.getPublishedAt();
            if (publishedAt != null && (latest == null || publishedAt.isAfter(latest))) {
                latest = publishedAt;
            }
        }
        return latest;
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
                    .comparingInt((AssignmentSectionEntity item) -> item.getSort() == null ? 0 : item.getSort())
                    .thenComparing(AssignmentSectionEntity::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        }
        return grouped;
    }
}
