package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkListenProgressDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkListenProgressEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkListenProgressMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业听力进度资源访问实现。
 */
@Repository
public class HomeworkListenProgressDbImpl implements HomeworkListenProgressDb {

    private final HomeworkListenProgressMapper homeworkListenProgressMapper;

    public HomeworkListenProgressDbImpl(HomeworkListenProgressMapper homeworkListenProgressMapper) {
        this.homeworkListenProgressMapper = homeworkListenProgressMapper;
    }

    @Override
    public HomeworkListenProgressEntity query(Long homeworkId, Long userId, Long homeworkLessonId) {
        return homeworkListenProgressMapper.selectOne(Wrappers.<HomeworkListenProgressEntity>lambdaQuery()
                .eq(HomeworkListenProgressEntity::getHomeworkId, homeworkId)
                .eq(HomeworkListenProgressEntity::getUserId, userId)
                .eq(HomeworkListenProgressEntity::getHomeworkLessonId, homeworkLessonId)
                .last("LIMIT 1"));
    }

    @Override
    public List<HomeworkListenProgressEntity> queryByHomeworkAndUser(Long homeworkId, Long userId) {
        return homeworkListenProgressMapper.selectList(Wrappers.<HomeworkListenProgressEntity>lambdaQuery()
                .eq(HomeworkListenProgressEntity::getHomeworkId, homeworkId)
                .eq(HomeworkListenProgressEntity::getUserId, userId));
    }

    @Override
    public HomeworkListenProgressEntity add(HomeworkListenProgressEntity entity) {
        homeworkListenProgressMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(HomeworkListenProgressEntity entity) {
        return homeworkListenProgressMapper.updateById(entity);
    }
}
