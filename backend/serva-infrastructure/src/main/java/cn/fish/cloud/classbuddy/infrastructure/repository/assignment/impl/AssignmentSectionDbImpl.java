package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentSectionDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentSectionMapper;
import com.baomidou.mybatisplus.core.batch.MybatisBatch;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.executor.BatchResult;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业板块快照资源访问实现。
 */
@Repository
public class AssignmentSectionDbImpl implements AssignmentSectionDb {

    private final AssignmentSectionMapper assignmentSectionMapper;

    private final SqlSessionFactory sqlSessionFactory;

    public AssignmentSectionDbImpl(AssignmentSectionMapper assignmentSectionMapper,
                                   SqlSessionFactory sqlSessionFactory) {
        this.assignmentSectionMapper = assignmentSectionMapper;
        this.sqlSessionFactory = sqlSessionFactory;
    }

    @Override
    public AssignmentSectionEntity add(AssignmentSectionEntity entity) {
        assignmentSectionMapper.insert(entity);
        return entity;
    }

    @Override
    public int addBatch(List<AssignmentSectionEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (AssignmentSectionEntity entity : entities) {
            assignmentSectionMapper.insert(entity);
            count++;
        }
        return count;
    }

    @Override
    public List<AssignmentSectionEntity> queryByAssignment(Long assignmentId) {
        return assignmentSectionMapper.selectList(Wrappers.<AssignmentSectionEntity>lambdaQuery()
                .eq(AssignmentSectionEntity::getAssignmentId, assignmentId)
                .orderByAsc(AssignmentSectionEntity::getSort)
                .orderByAsc(AssignmentSectionEntity::getId));
    }

    @Override
    public List<AssignmentSectionEntity> queryByAssignments(List<Long> assignmentIds) {
        if (assignmentIds == null || assignmentIds.isEmpty()) {
            return List.of();
        }
        return assignmentSectionMapper.selectList(Wrappers.<AssignmentSectionEntity>lambdaQuery()
                .in(AssignmentSectionEntity::getAssignmentId, assignmentIds)
                .orderByAsc(AssignmentSectionEntity::getAssignmentId)
                .orderByAsc(AssignmentSectionEntity::getSort)
                .orderByAsc(AssignmentSectionEntity::getId));
    }

    @Override
    public List<AssignmentSectionEntity> queryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return assignmentSectionMapper.selectList(Wrappers.<AssignmentSectionEntity>lambdaQuery()
                .in(AssignmentSectionEntity::getId, ids)
                .orderByAsc(AssignmentSectionEntity::getId));
    }

    @Override
    public int updateBatch(List<AssignmentSectionEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return 0;
        }
        MybatisBatch.Method<AssignmentSectionEntity> method =
                new MybatisBatch.Method<>(AssignmentSectionEntity.class);
        List<BatchResult> results = new MybatisBatch<>(sqlSessionFactory, entities).execute(method.updateById());
        int count = 0;
        for (BatchResult result : results) {
            for (int updateCount : result.getUpdateCounts()) {
                if (updateCount > 0) {
                    count += updateCount;
                }
            }
        }
        return count;
    }

    @Override
    public int remove(Long id) {
        return id == null ? 0 : assignmentSectionMapper.deleteById(id);
    }

    @Override
    public int removeByAssignment(Long assignmentId) {
        return assignmentSectionMapper.delete(Wrappers.<AssignmentSectionEntity>lambdaQuery()
                .eq(AssignmentSectionEntity::getAssignmentId, assignmentId));
    }

    @Override
    public long countByAssignment(Long assignmentId) {
        return assignmentSectionMapper.selectCount(Wrappers.<AssignmentSectionEntity>lambdaQuery()
                .eq(AssignmentSectionEntity::getAssignmentId, assignmentId));
    }
}
