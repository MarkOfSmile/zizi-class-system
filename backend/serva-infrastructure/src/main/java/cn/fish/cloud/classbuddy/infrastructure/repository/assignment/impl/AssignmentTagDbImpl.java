package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentTagDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentTagEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentTagMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业统计标签资源访问实现。
 */
@Repository
public class AssignmentTagDbImpl implements AssignmentTagDb {

    private final AssignmentTagMapper assignmentTagMapper;

    public AssignmentTagDbImpl(AssignmentTagMapper assignmentTagMapper) {
        this.assignmentTagMapper = assignmentTagMapper;
    }

    @Override
    public AssignmentTagEntity add(AssignmentTagEntity entity) {
        assignmentTagMapper.insert(entity);
        return entity;
    }

    @Override
    public List<AssignmentTagEntity> queryByAssignment(Long assignmentId) {
        return assignmentTagMapper.selectList(Wrappers.<AssignmentTagEntity>lambdaQuery()
                .eq(AssignmentTagEntity::getAssignmentId, assignmentId)
                .orderByAsc(AssignmentTagEntity::getSort)
                .orderByAsc(AssignmentTagEntity::getId));
    }

    @Override
    public int removeByAssignment(Long assignmentId) {
        return assignmentTagMapper.delete(Wrappers.<AssignmentTagEntity>lambdaQuery()
                .eq(AssignmentTagEntity::getAssignmentId, assignmentId));
    }
}
