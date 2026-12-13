package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentWeekSummaryDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekSummaryEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper.AssignmentWeekSummaryMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * 作业周汇总资源访问实现。
 */
@Repository
public class AssignmentWeekSummaryDbImpl implements AssignmentWeekSummaryDb {

    private final AssignmentWeekSummaryMapper assignmentWeekSummaryMapper;

    public AssignmentWeekSummaryDbImpl(AssignmentWeekSummaryMapper assignmentWeekSummaryMapper) {
        this.assignmentWeekSummaryMapper = assignmentWeekSummaryMapper;
    }

    @Override
    public AssignmentWeekSummaryEntity add(AssignmentWeekSummaryEntity entity) {
        assignmentWeekSummaryMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(AssignmentWeekSummaryEntity entity) {
        return assignmentWeekSummaryMapper.updateById(entity);
    }

    @Override
    public AssignmentWeekSummaryEntity queryById(Long id) {
        return id == null ? null : assignmentWeekSummaryMapper.selectById(id);
    }

    @Override
    public List<AssignmentWeekSummaryEntity> queryByClass(Long classId) {
        return assignmentWeekSummaryMapper.selectList(Wrappers.<AssignmentWeekSummaryEntity>lambdaQuery()
                .eq(AssignmentWeekSummaryEntity::getClassId, classId)
                .orderByDesc(AssignmentWeekSummaryEntity::getWeekStart)
                .orderByDesc(AssignmentWeekSummaryEntity::getId));
    }

    @Override
    public PageData<AssignmentWeekSummaryEntity> queryPageByClass(Long classId, long pageNum, long pageSize) {
        Page<AssignmentWeekSummaryEntity> page = assignmentWeekSummaryMapper.selectPage(Page.of(pageNum, pageSize),
                Wrappers.<AssignmentWeekSummaryEntity>lambdaQuery()
                        .eq(AssignmentWeekSummaryEntity::getClassId, classId)
                        .orderByDesc(AssignmentWeekSummaryEntity::getWeekStart)
                        .orderByDesc(AssignmentWeekSummaryEntity::getId));
        return PageData.of(page.getRecords(), page.getCurrent(), page.getSize(), page.getTotal());
    }

    @Override
    public AssignmentWeekSummaryEntity queryByClassAndWeek(Long classId, LocalDate weekStart) {
        return assignmentWeekSummaryMapper.selectOne(Wrappers.<AssignmentWeekSummaryEntity>lambdaQuery()
                .eq(AssignmentWeekSummaryEntity::getClassId, classId)
                .eq(AssignmentWeekSummaryEntity::getWeekStart, weekStart)
                .last("LIMIT 1"));
    }

    @Override
    public List<AssignmentWeekSummaryEntity> queryAllInWeek(LocalDate weekStart) {
        return assignmentWeekSummaryMapper.selectList(Wrappers.<AssignmentWeekSummaryEntity>lambdaQuery()
                .eq(AssignmentWeekSummaryEntity::getWeekStart, weekStart)
                .orderByAsc(AssignmentWeekSummaryEntity::getClassId)
                .orderByAsc(AssignmentWeekSummaryEntity::getId));
    }

    @Override
    public int removeByClass(Long classId) {
        return assignmentWeekSummaryMapper.delete(Wrappers.<AssignmentWeekSummaryEntity>lambdaQuery()
                .eq(AssignmentWeekSummaryEntity::getClassId, classId));
    }
}
