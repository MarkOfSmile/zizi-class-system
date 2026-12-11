package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkLessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkLessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkLessonMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业课文快照资源访问实现。
 */
@Repository
public class HomeworkLessonDbImpl implements HomeworkLessonDb {

    private final HomeworkLessonMapper homeworkLessonMapper;

    public HomeworkLessonDbImpl(HomeworkLessonMapper homeworkLessonMapper) {
        this.homeworkLessonMapper = homeworkLessonMapper;
    }

    @Override
    public List<HomeworkLessonEntity> queryByHomework(Long homeworkId) {
        return homeworkLessonMapper.selectList(Wrappers.<HomeworkLessonEntity>lambdaQuery()
                .eq(HomeworkLessonEntity::getHomeworkId, homeworkId)
                .orderByAsc(HomeworkLessonEntity::getSort)
                .orderByAsc(HomeworkLessonEntity::getId));
    }

    @Override
    public HomeworkLessonEntity queryById(Long id) {
        return id == null ? null : homeworkLessonMapper.selectById(id);
    }

    @Override
    public HomeworkLessonEntity add(HomeworkLessonEntity entity) {
        homeworkLessonMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(HomeworkLessonEntity entity) {
        return homeworkLessonMapper.updateById(entity);
    }

    @Override
    public int remove(Long id) {
        return id == null ? 0 : homeworkLessonMapper.deleteById(id);
    }
}
