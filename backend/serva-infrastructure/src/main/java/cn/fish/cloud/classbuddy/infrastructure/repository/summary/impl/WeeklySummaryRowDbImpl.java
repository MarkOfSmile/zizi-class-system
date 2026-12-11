package cn.fish.cloud.classbuddy.infrastructure.repository.summary.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryRowDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryRowEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.mapper.WeeklySummaryRowMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 周汇总学生行资源访问实现。
 */
@Repository
public class WeeklySummaryRowDbImpl implements WeeklySummaryRowDb {

    private final WeeklySummaryRowMapper weeklySummaryRowMapper;

    public WeeklySummaryRowDbImpl(WeeklySummaryRowMapper weeklySummaryRowMapper) {
        this.weeklySummaryRowMapper = weeklySummaryRowMapper;
    }

    @Override
    public List<WeeklySummaryRowEntity> queryBySummary(Long summaryId) {
        return weeklySummaryRowMapper.selectList(Wrappers.<WeeklySummaryRowEntity>lambdaQuery()
                .eq(WeeklySummaryRowEntity::getSummaryId, summaryId)
                .orderByAsc(WeeklySummaryRowEntity::getSortOrder)
                .orderByAsc(WeeklySummaryRowEntity::getId));
    }

    @Override
    public WeeklySummaryRowEntity queryBySummaryAndMember(Long summaryId, Long memberId) {
        return weeklySummaryRowMapper.selectOne(Wrappers.<WeeklySummaryRowEntity>lambdaQuery()
                .eq(WeeklySummaryRowEntity::getSummaryId, summaryId)
                .eq(WeeklySummaryRowEntity::getMemberId, memberId)
                .last("LIMIT 1"));
    }

    @Override
    public WeeklySummaryRowEntity add(WeeklySummaryRowEntity entity) {
        weeklySummaryRowMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(WeeklySummaryRowEntity entity) {
        return weeklySummaryRowMapper.updateById(entity);
    }

    @Override
    public int removeBySummary(Long summaryId) {
        return weeklySummaryRowMapper.delete(Wrappers.<WeeklySummaryRowEntity>lambdaQuery()
                .eq(WeeklySummaryRowEntity::getSummaryId, summaryId));
    }

    @Override
    public int removeBySummaryAndMember(Long summaryId, Long memberId) {
        return weeklySummaryRowMapper.delete(Wrappers.<WeeklySummaryRowEntity>lambdaQuery()
                .eq(WeeklySummaryRowEntity::getSummaryId, summaryId)
                .eq(WeeklySummaryRowEntity::getMemberId, memberId));
    }
}
