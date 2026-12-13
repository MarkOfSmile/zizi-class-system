package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentOtherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentOtherEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentOtherMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业其它任务提交资源访问实现。
 */
@Repository
public class AssignmentOtherDbImpl implements AssignmentOtherDb {

    private final AssignmentOtherMapper assignmentOtherMapper;

    public AssignmentOtherDbImpl(AssignmentOtherMapper assignmentOtherMapper) {
        this.assignmentOtherMapper = assignmentOtherMapper;
    }

    @Override
    public AssignmentOtherEntity add(AssignmentOtherEntity entity) {
        assignmentOtherMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(AssignmentOtherEntity entity) {
        return assignmentOtherMapper.updateById(entity);
    }

    @Override
    public AssignmentOtherEntity queryById(Long id) {
        return id == null ? null : assignmentOtherMapper.selectById(id);
    }

    @Override
    public int clearGrade(Long id) {
        if (id == null) {
            return 0;
        }
        return assignmentOtherMapper.update(null, Wrappers.<AssignmentOtherEntity>lambdaUpdate()
                .set(AssignmentOtherEntity::getManualScore, null)
                .set(AssignmentOtherEntity::getGradedAt, null)
                .set(AssignmentOtherEntity::getGradedBy, null)
                .eq(AssignmentOtherEntity::getId, id));
    }

    @Override
    public AssignmentOtherEntity queryByAssignmentAndUser(Long assignmentId, Long userId) {
        return assignmentOtherMapper.selectOne(Wrappers.<AssignmentOtherEntity>lambdaQuery()
                .eq(AssignmentOtherEntity::getAssignmentId, assignmentId)
                .eq(AssignmentOtherEntity::getUserId, userId)
                .last("LIMIT 1"));
    }

    @Override
    public List<AssignmentOtherEntity> queryByAssignment(Long assignmentId) {
        return assignmentOtherMapper.selectList(Wrappers.<AssignmentOtherEntity>lambdaQuery()
                .eq(AssignmentOtherEntity::getAssignmentId, assignmentId)
                .orderByAsc(AssignmentOtherEntity::getId));
    }

    @Override
    public List<AssignmentOtherEntity> queryByAssignmentsAndUser(List<Long> assignmentIds, Long userId) {
        if (assignmentIds == null || assignmentIds.isEmpty()) {
            return List.of();
        }
        return assignmentOtherMapper.selectList(Wrappers.<AssignmentOtherEntity>lambdaQuery()
                .in(AssignmentOtherEntity::getAssignmentId, assignmentIds)
                .eq(AssignmentOtherEntity::getUserId, userId)
                .orderByAsc(AssignmentOtherEntity::getId));
    }

    @Override
    public long countByAssignmentAndStatus(Long assignmentId, Integer status) {
        return assignmentOtherMapper.selectCount(Wrappers.<AssignmentOtherEntity>lambdaQuery()
                .eq(AssignmentOtherEntity::getAssignmentId, assignmentId)
                .eq(AssignmentOtherEntity::getStatus, status));
    }
}
