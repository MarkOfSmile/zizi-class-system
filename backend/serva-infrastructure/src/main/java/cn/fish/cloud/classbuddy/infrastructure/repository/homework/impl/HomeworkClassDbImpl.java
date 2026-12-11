package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkClassMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业目标班级资源访问实现。
 */
@Repository
public class HomeworkClassDbImpl implements HomeworkClassDb {

    private final HomeworkClassMapper homeworkClassMapper;

    public HomeworkClassDbImpl(HomeworkClassMapper homeworkClassMapper) {
        this.homeworkClassMapper = homeworkClassMapper;
    }

    @Override
    public List<HomeworkClassEntity> queryByHomework(Long homeworkId) {
        return homeworkClassMapper.selectList(Wrappers.<HomeworkClassEntity>lambdaQuery()
                .eq(HomeworkClassEntity::getHomeworkId, homeworkId)
                .orderByAsc(HomeworkClassEntity::getId));
    }

    @Override
    public List<HomeworkClassEntity> queryByClass(Long classId) {
        return homeworkClassMapper.selectList(Wrappers.<HomeworkClassEntity>lambdaQuery()
                .eq(HomeworkClassEntity::getClassId, classId)
                .orderByAsc(HomeworkClassEntity::getId));
    }

    @Override
    public HomeworkClassEntity queryByHomeworkAndClass(Long homeworkId, Long classId) {
        return homeworkClassMapper.selectOne(Wrappers.<HomeworkClassEntity>lambdaQuery()
                .eq(HomeworkClassEntity::getHomeworkId, homeworkId)
                .eq(HomeworkClassEntity::getClassId, classId)
                .last("LIMIT 1"));
    }

    @Override
    public HomeworkClassEntity add(HomeworkClassEntity entity) {
        homeworkClassMapper.insert(entity);
        return entity;
    }

    @Override
    public int removeByHomework(Long homeworkId) {
        return homeworkClassMapper.delete(Wrappers.<HomeworkClassEntity>lambdaQuery()
                .eq(HomeworkClassEntity::getHomeworkId, homeworkId));
    }

    @Override
    public int removeByClass(Long classId) {
        return homeworkClassMapper.delete(Wrappers.<HomeworkClassEntity>lambdaQuery()
                .eq(HomeworkClassEntity::getClassId, classId));
    }
}
