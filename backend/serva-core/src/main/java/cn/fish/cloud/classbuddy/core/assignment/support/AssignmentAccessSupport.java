package cn.fish.cloud.classbuddy.core.assignment.support;

import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.errorcode.ClassErrorCode;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTeacherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 作业访问校验：创建者归属、班级教师权限、作业目标班级与学生可见性。
 */
@Component
@RequiredArgsConstructor
public class AssignmentAccessSupport {

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final ClassTeacherDb classTeacherDb;

    private final AssignmentDb assignmentDb;

    private final AssignmentClassDb assignmentClassDb;

    /**
     * 查询未删除作业，不存在返回 16014。
     *
     * @param id 作业 id
     * @return 作业实体
     */
    public AssignmentEntity requireAssignment(Long id) {
        AssignmentEntity assignment = id == null ? null : assignmentDb.queryById(id);
        if (assignment == null) {
            throw AssignmentErrorCode.ASSIGNMENT_NOT_FOUND.toException();
        }
        return assignment;
    }

    /**
     * 校验老师是作业创建者。
     *
     * @param userId       老师用户 id
     * @param assignmentId 作业 id
     * @return 作业实体
     */
    public AssignmentEntity requireOwnedAssignment(Long userId, Long assignmentId) {
        AssignmentEntity assignment = requireAssignment(assignmentId);
        if (userId == null || !userId.equals(assignment.getTeacherId())) {
            throw AssignmentErrorCode.ASSIGNMENT_NOT_FOUND.toException();
        }
        return assignment;
    }

    /**
     * 校验老师是班级创建者。
     *
     * @param userId  老师用户 id
     * @param classId 班级 id
     * @return 班级实体
     */
    public ClassEntity requireOwnedClass(Long userId, Long classId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        if (clazz == null || userId == null || !userId.equals(clazz.getTeacherId())) {
            throw ClassErrorCode.CLASS_NOT_FOUND.toException();
        }
        return clazz;
    }

    /**
     * 校验老师是班级创建者或协作教师。
     *
     * @param userId  老师用户 id
     * @param classId 班级 id
     * @return 班级实体
     */
    public ClassEntity requireClassTeacher(Long userId, Long classId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        if (clazz == null || userId == null) {
            throw ClassErrorCode.CLASS_NOT_FOUND.toException();
        }
        if (userId.equals(clazz.getTeacherId()) || classTeacherDb.queryByClassAndUser(classId, userId) != null) {
            return clazz;
        }
        throw ClassErrorCode.CLASS_NOT_FOUND.toException();
    }

    /**
     * 查询作业目标班级（未删除），按作业-班级关系创建顺序返回。
     *
     * @param assignmentId 作业 id
     * @return 班级列表
     */
    public List<ClassEntity> listTargetClasses(Long assignmentId) {
        List<AssignmentClassEntity> relations = assignmentClassDb.queryByAssignment(assignmentId);
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> classIds = relations.stream()
                .map(AssignmentClassEntity::getClassId)
                .distinct()
                .toList();
        Map<Long, ClassEntity> classById = new HashMap<>();
        for (ClassEntity clazz : classDb.queryByIds(classIds)) {
            classById.put(clazz.getId(), clazz);
        }
        List<ClassEntity> result = new ArrayList<>(classIds.size());
        for (AssignmentClassEntity relation : relations) {
            ClassEntity clazz = classById.get(relation.getClassId());
            if (clazz != null) {
                result.add(clazz);
            }
        }
        return result;
    }

    /**
     * 判断老师是否为作业任一目标班级的教师（创建者或协作教师）。
     *
     * @param userId     老师用户 id
     * @param assignment 作业实体
     * @return 是返回 true
     */
    public boolean isClassTeacherOfAssignment(Long userId, AssignmentEntity assignment) {
        if (assignment == null || userId == null) {
            return false;
        }
        for (ClassEntity clazz : listTargetClasses(assignment.getId())) {
            if (userId.equals(clazz.getTeacherId()) || classTeacherDb.queryByClassAndUser(clazz.getId(), userId) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * 校验学生对该作业可见：任一目标班级当前成员，且加入时间不晚于发布时间。
     *
     * @param assignment 作业实体
     * @param userId     学生用户 id
     * @return 命中的班级成员
     */
    public ClassMemberEntity requireVisibleMember(AssignmentEntity assignment, Long userId) {
        if (assignment == null || userId == null) {
            throw AssignmentErrorCode.ASSIGNMENT_NOT_FOUND.toException();
        }
        for (ClassEntity clazz : listTargetClasses(assignment.getId())) {
            ClassMemberEntity member = classMemberDb.queryByClassAndUser(clazz.getId(), userId);
            if (member == null || member.getJoined() == null || member.getJoined() != 1) {
                continue;
            }
            if (member.getJoinedAt() != null && assignment.getPublishedAt() != null
                    && assignment.getPublishedAt().isBefore(member.getJoinedAt())) {
                continue;
            }
            return member;
        }
        throw AssignmentErrorCode.ASSIGNMENT_NOT_FOUND.toException();
    }
}
