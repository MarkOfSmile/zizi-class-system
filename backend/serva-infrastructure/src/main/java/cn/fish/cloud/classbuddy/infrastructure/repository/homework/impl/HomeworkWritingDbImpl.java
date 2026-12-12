package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkWritingDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkWritingMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业书写任务资源访问实现。
 */
@Repository
public class HomeworkWritingDbImpl implements HomeworkWritingDb {

    private final HomeworkWritingMapper homeworkWritingMapper;

    public HomeworkWritingDbImpl(HomeworkWritingMapper homeworkWritingMapper) {
        this.homeworkWritingMapper = homeworkWritingMapper;
    }

    @Override
    public HomeworkWritingEntity query(Long homeworkId, Long userId) {
        return homeworkWritingMapper.selectOne(Wrappers.<HomeworkWritingEntity>lambdaQuery()
                .eq(HomeworkWritingEntity::getHomeworkId, homeworkId)
                .eq(HomeworkWritingEntity::getUserId, userId)
                .last("LIMIT 1"));
    }

    @Override
    public HomeworkWritingEntity queryById(Long id) {
        return id == null ? null : homeworkWritingMapper.selectById(id);
    }

    @Override
    public List<HomeworkWritingEntity> queryPendingByHomeworkIds(List<Long> homeworkIds) {
        if (homeworkIds == null || homeworkIds.isEmpty()) {
            return List.of();
        }
        return homeworkWritingMapper.selectList(Wrappers.<HomeworkWritingEntity>lambdaQuery()
                .in(HomeworkWritingEntity::getHomeworkId, homeworkIds)
                .eq(HomeworkWritingEntity::getStatus, 1)
                .orderByDesc(HomeworkWritingEntity::getSubmittedAt)
                .orderByDesc(HomeworkWritingEntity::getId));
    }

    @Override
    public HomeworkWritingEntity add(HomeworkWritingEntity entity) {
        homeworkWritingMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(HomeworkWritingEntity entity) {
        return homeworkWritingMapper.updateById(entity);
    }

    @Override
    public int clearGrade(Long id) {
        return homeworkWritingMapper.update(null, Wrappers.<HomeworkWritingEntity>lambdaUpdate()
                .eq(HomeworkWritingEntity::getId, id)
                .set(HomeworkWritingEntity::getGradedAt, null)
                .set(HomeworkWritingEntity::getGradedBy, null));
    }
}
