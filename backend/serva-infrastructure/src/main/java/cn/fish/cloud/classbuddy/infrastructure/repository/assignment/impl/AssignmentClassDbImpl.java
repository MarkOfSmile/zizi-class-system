package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentClassMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 作业目标班级资源访问实现。
 */
@Repository
public class AssignmentClassDbImpl implements AssignmentClassDb {

    private final AssignmentClassMapper assignmentClassMapper;

    public AssignmentClassDbImpl(AssignmentClassMapper assignmentClassMapper) {
        this.assignmentClassMapper = assignmentClassMapper;
    }

    @Override
    public AssignmentClassEntity add(AssignmentClassEntity entity) {
        assignmentClassMapper.insert(entity);
        return entity;
    }

    @Override
    public List<AssignmentClassEntity> queryByAssignment(Long assignmentId) {
        return assignmentClassMapper.selectList(Wrappers.<AssignmentClassEntity>lambdaQuery()
                .eq(AssignmentClassEntity::getAssignmentId, assignmentId)
                .orderByAsc(AssignmentClassEntity::getId));
    }

    @Override
    public AssignmentClassEntity queryByAssignmentAndClass(Long assignmentId, Long classId) {
        return assignmentClassMapper.selectOne(Wrappers.<AssignmentClassEntity>lambdaQuery()
                .eq(AssignmentClassEntity::getAssignmentId, assignmentId)
                .eq(AssignmentClassEntity::getClassId, classId)
                .last("LIMIT 1"));
    }

    @Override
    public List<AssignmentClassEntity> queryByClass(Long classId) {
        return assignmentClassMapper.selectList(Wrappers.<AssignmentClassEntity>lambdaQuery()
                .eq(AssignmentClassEntity::getClassId, classId)
                .orderByAsc(AssignmentClassEntity::getId));
    }

    @Override
    public List<AssignmentClassEntity> queryByClasses(List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        return assignmentClassMapper.selectList(Wrappers.<AssignmentClassEntity>lambdaQuery()
                .in(AssignmentClassEntity::getClassId, classIds)
                .orderByAsc(AssignmentClassEntity::getId));
    }

    @Override
    public long countByClass(Long classId) {
        return assignmentClassMapper.selectCount(Wrappers.<AssignmentClassEntity>lambdaQuery()
                .eq(AssignmentClassEntity::getClassId, classId));
    }

    @Override
    public int removeByClass(Long classId) {
        return assignmentClassMapper.delete(Wrappers.<AssignmentClassEntity>lambdaQuery()
                .eq(AssignmentClassEntity::getClassId, classId));
    }

    @Override
    public int removeByAssignment(Long assignmentId) {
        return assignmentClassMapper.delete(Wrappers.<AssignmentClassEntity>lambdaQuery()
                .eq(AssignmentClassEntity::getAssignmentId, assignmentId));
    }

    @Override
    public List<Long> queryClassIdsByAssignmentIds(List<Long> assignmentIds) {
        if (assignmentIds == null || assignmentIds.isEmpty()) {
            return List.of();
        }
        List<AssignmentClassEntity> relations = assignmentClassMapper.selectList(
                Wrappers.<AssignmentClassEntity>lambdaQuery()
                        .in(AssignmentClassEntity::getAssignmentId, assignmentIds)
                        .orderByAsc(AssignmentClassEntity::getId));
        Set<Long> classIds = new LinkedHashSet<>();
        for (AssignmentClassEntity relation : relations) {
            classIds.add(relation.getClassId());
        }
        return List.copyOf(classIds);
    }
}
