package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentRecordingDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentRecordingEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentRecordingMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业读/背录音结果资源访问实现。
 */
@Repository
public class AssignmentRecordingDbImpl implements AssignmentRecordingDb {

    private final AssignmentRecordingMapper assignmentRecordingMapper;

    public AssignmentRecordingDbImpl(AssignmentRecordingMapper assignmentRecordingMapper) {
        this.assignmentRecordingMapper = assignmentRecordingMapper;
    }

    @Override
    public AssignmentRecordingEntity add(AssignmentRecordingEntity entity) {
        assignmentRecordingMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(AssignmentRecordingEntity entity) {
        return assignmentRecordingMapper.updateById(entity);
    }

    @Override
    public AssignmentRecordingEntity queryById(Long id) {
        return id == null ? null : assignmentRecordingMapper.selectById(id);
    }

    @Override
    public List<AssignmentRecordingEntity> queryByAssignmentAndUser(Long assignmentId, Long userId) {
        return assignmentRecordingMapper.selectList(Wrappers.<AssignmentRecordingEntity>lambdaQuery()
                .eq(AssignmentRecordingEntity::getAssignmentId, assignmentId)
                .eq(AssignmentRecordingEntity::getUserId, userId)
                .orderByAsc(AssignmentRecordingEntity::getId));
    }

    @Override
    public List<AssignmentRecordingEntity> queryBySectionAndUser(Long sectionId, Long userId, Integer mode) {
        return assignmentRecordingMapper.selectList(Wrappers.<AssignmentRecordingEntity>lambdaQuery()
                .eq(AssignmentRecordingEntity::getSectionId, sectionId)
                .eq(AssignmentRecordingEntity::getUserId, userId)
                .eq(AssignmentRecordingEntity::getMode, mode)
                .orderByDesc(AssignmentRecordingEntity::getSubmittedAt)
                .orderByDesc(AssignmentRecordingEntity::getId));
    }

    @Override
    public List<AssignmentRecordingEntity> queryByAssignmentAndUserAndMode(Long assignmentId, Long userId,
                                                                           Integer mode) {
        return assignmentRecordingMapper.selectList(Wrappers.<AssignmentRecordingEntity>lambdaQuery()
                .eq(AssignmentRecordingEntity::getAssignmentId, assignmentId)
                .eq(AssignmentRecordingEntity::getUserId, userId)
                .eq(AssignmentRecordingEntity::getMode, mode)
                .orderByDesc(AssignmentRecordingEntity::getSubmittedAt)
                .orderByDesc(AssignmentRecordingEntity::getId));
    }

    @Override
    public List<AssignmentRecordingEntity> queryByAssignment(Long assignmentId) {
        return assignmentRecordingMapper.selectList(Wrappers.<AssignmentRecordingEntity>lambdaQuery()
                .eq(AssignmentRecordingEntity::getAssignmentId, assignmentId)
                .orderByAsc(AssignmentRecordingEntity::getId));
    }

    @Override
    public long countBySectionAndUserAndMinScore(Long sectionId, Long userId, Integer mode, Integer minScore) {
        return assignmentRecordingMapper.countBySectionAndUserAndMinScore(sectionId, userId, mode, minScore);
    }
}
