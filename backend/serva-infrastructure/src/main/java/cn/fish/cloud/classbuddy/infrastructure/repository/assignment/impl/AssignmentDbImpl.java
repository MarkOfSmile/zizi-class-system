package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 班级作业资源访问实现。
 */
@Repository
public class AssignmentDbImpl implements AssignmentDb {

    private final AssignmentMapper assignmentMapper;

    public AssignmentDbImpl(AssignmentMapper assignmentMapper) {
        this.assignmentMapper = assignmentMapper;
    }

    @Override
    public AssignmentEntity queryById(Long id) {
        return id == null ? null : assignmentMapper.selectById(id);
    }

    @Override
    public List<AssignmentEntity> queryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return assignmentMapper.selectList(Wrappers.<AssignmentEntity>lambdaQuery()
                .in(AssignmentEntity::getId, ids));
    }

    @Override
    public List<AssignmentEntity> queryByTeacherPublishedBetween(Long teacherId, LocalDateTime start,
                                                                 LocalDateTime end) {
        return assignmentMapper.selectList(Wrappers.<AssignmentEntity>lambdaQuery()
                .eq(AssignmentEntity::getTeacherId, teacherId)
                .ge(AssignmentEntity::getPublishedAt, start)
                .lt(AssignmentEntity::getPublishedAt, end)
                .orderByAsc(AssignmentEntity::getPublishedAt)
                .orderByAsc(AssignmentEntity::getId));
    }

    @Override
    public List<AssignmentEntity> queryByPublishedBetween(LocalDateTime start, LocalDateTime end) {
        return assignmentMapper.selectList(Wrappers.<AssignmentEntity>lambdaQuery()
                .ge(AssignmentEntity::getPublishedAt, start)
                .lt(AssignmentEntity::getPublishedAt, end)
                .orderByAsc(AssignmentEntity::getPublishedAt)
                .orderByAsc(AssignmentEntity::getId));
    }

    @Override
    public AssignmentEntity add(AssignmentEntity entity) {
        assignmentMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(AssignmentEntity entity) {
        return assignmentMapper.updateById(entity);
    }
}
