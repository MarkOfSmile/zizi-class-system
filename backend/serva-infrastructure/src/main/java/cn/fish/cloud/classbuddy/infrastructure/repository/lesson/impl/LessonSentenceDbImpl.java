package cn.fish.cloud.classbuddy.infrastructure.repository.lesson.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonSentenceDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.mapper.LessonSentenceMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 朗读课文句子资源访问实现。
 */
@Repository
public class LessonSentenceDbImpl implements LessonSentenceDb {

    private final LessonSentenceMapper lessonSentenceMapper;

    public LessonSentenceDbImpl(LessonSentenceMapper lessonSentenceMapper) {
        this.lessonSentenceMapper = lessonSentenceMapper;
    }

    @Override
    public List<LessonSentenceEntity> queryByLesson(Long lessonId) {
        return lessonSentenceMapper.selectList(Wrappers.<LessonSentenceEntity>lambdaQuery()
                .eq(LessonSentenceEntity::getLessonId, lessonId)
                .orderByAsc(LessonSentenceEntity::getSeq)
                .orderByAsc(LessonSentenceEntity::getId));
    }

    @Override
    public List<LessonSentenceEntity> queryAllActive() {
        return lessonSentenceMapper.selectList(Wrappers.<LessonSentenceEntity>lambdaQuery()
                .orderByAsc(LessonSentenceEntity::getId));
    }

    @Override
    public LessonSentenceEntity queryById(Long id) {
        return lessonSentenceMapper.selectById(id);
    }

    @Override
    public LessonSentenceEntity add(LessonSentenceEntity entity) {
        lessonSentenceMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(LessonSentenceEntity entity) {
        return lessonSentenceMapper.updateById(entity);
    }

    @Override
    public int remove(Long id) {
        return lessonSentenceMapper.deleteById(id);
    }

    @Override
    public int removeByLesson(Long lessonId) {
        return lessonSentenceMapper.delete(Wrappers.<LessonSentenceEntity>lambdaQuery()
                .eq(LessonSentenceEntity::getLessonId, lessonId));
    }

    @Override
    public int updateTiming(Long id, Integer startMs, Integer endMs) {
        return lessonSentenceMapper.update(null, Wrappers.<LessonSentenceEntity>lambdaUpdate()
                .eq(LessonSentenceEntity::getId, id)
                .set(LessonSentenceEntity::getStartMs, startMs)
                .set(LessonSentenceEntity::getEndMs, endMs)
                .set(LessonSentenceEntity::getUpdatedAt, LocalDateTime.now()));
    }
}
