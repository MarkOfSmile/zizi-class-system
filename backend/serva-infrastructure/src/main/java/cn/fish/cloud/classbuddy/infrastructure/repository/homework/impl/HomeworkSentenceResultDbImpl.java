package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkSentenceResultDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkSentenceResultEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkSentenceResultMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业逐句评测结果资源访问实现。
 */
@Repository
public class HomeworkSentenceResultDbImpl implements HomeworkSentenceResultDb {

    private final HomeworkSentenceResultMapper homeworkSentenceResultMapper;

    public HomeworkSentenceResultDbImpl(HomeworkSentenceResultMapper homeworkSentenceResultMapper) {
        this.homeworkSentenceResultMapper = homeworkSentenceResultMapper;
    }

    @Override
    public HomeworkSentenceResultEntity query(Long homeworkId, Long userId, Integer taskType,
                                              Long homeworkLessonId, Integer seq) {
        return homeworkSentenceResultMapper.selectOne(Wrappers.<HomeworkSentenceResultEntity>lambdaQuery()
                .eq(HomeworkSentenceResultEntity::getHomeworkId, homeworkId)
                .eq(HomeworkSentenceResultEntity::getUserId, userId)
                .eq(HomeworkSentenceResultEntity::getTaskType, taskType)
                .eq(HomeworkSentenceResultEntity::getHomeworkLessonId, homeworkLessonId)
                .eq(HomeworkSentenceResultEntity::getSeq, seq)
                .last("LIMIT 1"));
    }

    @Override
    public List<HomeworkSentenceResultEntity> queryByHomeworkUserTask(Long homeworkId, Long userId,
                                                                      Integer taskType) {
        return homeworkSentenceResultMapper.selectList(Wrappers.<HomeworkSentenceResultEntity>lambdaQuery()
                .eq(HomeworkSentenceResultEntity::getHomeworkId, homeworkId)
                .eq(HomeworkSentenceResultEntity::getUserId, userId)
                .eq(HomeworkSentenceResultEntity::getTaskType, taskType));
    }

    @Override
    public List<HomeworkSentenceResultEntity> queryByHomeworkUser(Long homeworkId, Long userId) {
        return homeworkSentenceResultMapper.selectList(Wrappers.<HomeworkSentenceResultEntity>lambdaQuery()
                .eq(HomeworkSentenceResultEntity::getHomeworkId, homeworkId)
                .eq(HomeworkSentenceResultEntity::getUserId, userId));
    }

    @Override
    public HomeworkSentenceResultEntity add(HomeworkSentenceResultEntity entity) {
        homeworkSentenceResultMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(HomeworkSentenceResultEntity entity) {
        return homeworkSentenceResultMapper.updateById(entity);
    }
}
