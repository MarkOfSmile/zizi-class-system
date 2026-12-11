package cn.fish.cloud.classbuddy.infrastructure.repository.summary.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.mapper.WeeklySummaryMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * 周汇总资源访问实现。
 */
@Repository
public class WeeklySummaryDbImpl implements WeeklySummaryDb {

    private final WeeklySummaryMapper weeklySummaryMapper;

    public WeeklySummaryDbImpl(WeeklySummaryMapper weeklySummaryMapper) {
        this.weeklySummaryMapper = weeklySummaryMapper;
    }

    @Override
    public WeeklySummaryEntity queryByClassAndWeek(Long classId, LocalDate weekStart) {
        return weeklySummaryMapper.selectOne(Wrappers.<WeeklySummaryEntity>lambdaQuery()
                .eq(WeeklySummaryEntity::getClassId, classId)
                .eq(WeeklySummaryEntity::getWeekStart, weekStart)
                .last("LIMIT 1"));
    }

    @Override
    public WeeklySummaryEntity queryById(Long id) {
        return id == null ? null : weeklySummaryMapper.selectById(id);
    }

    @Override
    public PageData<WeeklySummaryEntity> queryPageByClass(Long classId, long pageNum, long pageSize) {
        Page<WeeklySummaryEntity> page = weeklySummaryMapper.selectPage(Page.of(pageNum, pageSize),
                Wrappers.<WeeklySummaryEntity>lambdaQuery()
                        .eq(WeeklySummaryEntity::getClassId, classId)
                        .orderByDesc(WeeklySummaryEntity::getWeekStart));
        return PageData.of(page.getRecords(), page.getCurrent(), page.getSize(), page.getTotal());
    }

    @Override
    public List<WeeklySummaryEntity> queryByClass(Long classId) {
        return weeklySummaryMapper.selectList(Wrappers.<WeeklySummaryEntity>lambdaQuery()
                .eq(WeeklySummaryEntity::getClassId, classId)
                .orderByDesc(WeeklySummaryEntity::getWeekStart));
    }

    @Override
    public WeeklySummaryEntity queryLatestByClass(Long classId) {
        return weeklySummaryMapper.selectOne(Wrappers.<WeeklySummaryEntity>lambdaQuery()
                .eq(WeeklySummaryEntity::getClassId, classId)
                .orderByDesc(WeeklySummaryEntity::getWeekStart)
                .last("LIMIT 1"));
    }

    @Override
    public WeeklySummaryEntity add(WeeklySummaryEntity entity) {
        weeklySummaryMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(WeeklySummaryEntity entity) {
        return weeklySummaryMapper.updateById(entity);
    }

    @Override
    public int removeByClass(Long classId) {
        return weeklySummaryMapper.delete(Wrappers.<WeeklySummaryEntity>lambdaQuery()
                .eq(WeeklySummaryEntity::getClassId, classId));
    }
}
