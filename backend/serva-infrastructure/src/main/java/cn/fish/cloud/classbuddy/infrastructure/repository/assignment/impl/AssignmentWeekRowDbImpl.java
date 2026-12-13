package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentWeekRowDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekRowEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentWeekRowMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业周汇总学生行资源访问实现。
 */
@Repository
public class AssignmentWeekRowDbImpl implements AssignmentWeekRowDb {

    private final AssignmentWeekRowMapper assignmentWeekRowMapper;

    public AssignmentWeekRowDbImpl(AssignmentWeekRowMapper assignmentWeekRowMapper) {
        this.assignmentWeekRowMapper = assignmentWeekRowMapper;
    }

    @Override
    public AssignmentWeekRowEntity add(AssignmentWeekRowEntity entity) {
        assignmentWeekRowMapper.insert(entity);
        return entity;
    }

    @Override
    public int addBatch(List<AssignmentWeekRowEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (AssignmentWeekRowEntity entity : entities) {
            assignmentWeekRowMapper.insert(entity);
            count++;
        }
        return count;
    }

    @Override
    public List<AssignmentWeekRowEntity> queryBySummary(Long summaryId) {
        return assignmentWeekRowMapper.selectList(Wrappers.<AssignmentWeekRowEntity>lambdaQuery()
                .eq(AssignmentWeekRowEntity::getSummaryId, summaryId)
                .orderByAsc(AssignmentWeekRowEntity::getSortOrder)
                .orderByAsc(AssignmentWeekRowEntity::getId));
    }

    @Override
    public AssignmentWeekRowEntity queryBySummaryAndMember(Long summaryId, Long memberId) {
        return assignmentWeekRowMapper.selectOne(Wrappers.<AssignmentWeekRowEntity>lambdaQuery()
                .eq(AssignmentWeekRowEntity::getSummaryId, summaryId)
                .eq(AssignmentWeekRowEntity::getMemberId, memberId)
                .last("LIMIT 1"));
    }

    @Override
    public int removeBySummary(Long summaryId) {
        return assignmentWeekRowMapper.delete(Wrappers.<AssignmentWeekRowEntity>lambdaQuery()
                .eq(AssignmentWeekRowEntity::getSummaryId, summaryId));
    }

    @Override
    public int removeBySummaryAndMember(Long summaryId, Long memberId) {
        return assignmentWeekRowMapper.delete(Wrappers.<AssignmentWeekRowEntity>lambdaQuery()
                .eq(AssignmentWeekRowEntity::getSummaryId, summaryId)
                .eq(AssignmentWeekRowEntity::getMemberId, memberId));
    }
}
