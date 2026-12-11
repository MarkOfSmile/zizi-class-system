package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkTaskStatusDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkTaskStatusEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkTaskStatusMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业任务状态资源访问实现。
 */
@Repository
public class HomeworkTaskStatusDbImpl implements HomeworkTaskStatusDb {

    private final HomeworkTaskStatusMapper homeworkTaskStatusMapper;

    public HomeworkTaskStatusDbImpl(HomeworkTaskStatusMapper homeworkTaskStatusMapper) {
        this.homeworkTaskStatusMapper = homeworkTaskStatusMapper;
    }

    @Override
    public HomeworkTaskStatusEntity query(Long homeworkId, Long userId, Integer taskType) {
        return homeworkTaskStatusMapper.selectOne(Wrappers.<HomeworkTaskStatusEntity>lambdaQuery()
                .eq(HomeworkTaskStatusEntity::getHomeworkId, homeworkId)
                .eq(HomeworkTaskStatusEntity::getUserId, userId)
                .eq(HomeworkTaskStatusEntity::getTaskType, taskType)
                .last("LIMIT 1"));
    }

    @Override
    public List<HomeworkTaskStatusEntity> queryByHomeworkAndUser(Long homeworkId, Long userId) {
        return homeworkTaskStatusMapper.selectList(Wrappers.<HomeworkTaskStatusEntity>lambdaQuery()
                .eq(HomeworkTaskStatusEntity::getHomeworkId, homeworkId)
                .eq(HomeworkTaskStatusEntity::getUserId, userId));
    }

    @Override
    public HomeworkTaskStatusEntity add(HomeworkTaskStatusEntity entity) {
        homeworkTaskStatusMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(HomeworkTaskStatusEntity entity) {
        return homeworkTaskStatusMapper.updateById(entity);
    }
}
