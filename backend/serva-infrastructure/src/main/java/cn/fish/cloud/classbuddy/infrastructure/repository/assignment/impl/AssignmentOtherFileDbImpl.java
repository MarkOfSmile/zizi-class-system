package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentOtherFileDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentOtherFileEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentOtherFileMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业其它任务附件资源访问实现。
 */
@Repository
public class AssignmentOtherFileDbImpl implements AssignmentOtherFileDb {

    private final AssignmentOtherFileMapper assignmentOtherFileMapper;

    public AssignmentOtherFileDbImpl(AssignmentOtherFileMapper assignmentOtherFileMapper) {
        this.assignmentOtherFileMapper = assignmentOtherFileMapper;
    }

    @Override
    public AssignmentOtherFileEntity add(AssignmentOtherFileEntity entity) {
        assignmentOtherFileMapper.insert(entity);
        return entity;
    }

    @Override
    public AssignmentOtherFileEntity queryById(Long id) {
        return id == null ? null : assignmentOtherFileMapper.selectById(id);
    }

    @Override
    public List<AssignmentOtherFileEntity> queryByOther(Long otherId) {
        return assignmentOtherFileMapper.selectList(Wrappers.<AssignmentOtherFileEntity>lambdaQuery()
                .eq(AssignmentOtherFileEntity::getOtherId, otherId)
                .orderByAsc(AssignmentOtherFileEntity::getSort)
                .orderByAsc(AssignmentOtherFileEntity::getId));
    }

    @Override
    public long countByOther(Long otherId) {
        return assignmentOtherFileMapper.selectCount(Wrappers.<AssignmentOtherFileEntity>lambdaQuery()
                .eq(AssignmentOtherFileEntity::getOtherId, otherId));
    }

    @Override
    public int removeByOther(Long otherId) {
        return assignmentOtherFileMapper.delete(Wrappers.<AssignmentOtherFileEntity>lambdaQuery()
                .eq(AssignmentOtherFileEntity::getOtherId, otherId));
    }

    @Override
    public int removeById(Long id) {
        return id == null ? 0 : assignmentOtherFileMapper.deleteById(id);
    }
}
