package cn.fish.cloud.classbuddy.infrastructure.repository.lesson.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.mapper.LessonMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 朗读课文资源访问实现。
 */
@Repository
public class LessonDbImpl implements LessonDb {

    private final LessonMapper lessonMapper;

    public LessonDbImpl(LessonMapper lessonMapper) {
        this.lessonMapper = lessonMapper;
    }

    @Override
    public List<LessonEntity> queryByTextbook(Long textbookId) {
        return lessonMapper.selectList(Wrappers.<LessonEntity>lambdaQuery()
                .eq(LessonEntity::getTextbookId, textbookId)
                .orderByAsc(LessonEntity::getUnitSort)
                .orderByAsc(LessonEntity::getCreatedAt)
                .orderByAsc(LessonEntity::getId));
    }

    @Override
    public List<LessonEntity> queryAllActive() {
        return lessonMapper.selectList(Wrappers.<LessonEntity>lambdaQuery()
                .orderByAsc(LessonEntity::getId));
    }

    @Override
    public LessonEntity queryById(Long id) {
        return lessonMapper.selectById(id);
    }

    @Override
    public LessonEntity add(LessonEntity entity) {
        lessonMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(LessonEntity entity) {
        return lessonMapper.updateById(entity);
    }

    @Override
    public int remove(Long id) {
        return lessonMapper.deleteById(id);
    }

    @Override
    public int removeByTextbook(Long textbookId) {
        return lessonMapper.delete(Wrappers.<LessonEntity>lambdaQuery()
                .eq(LessonEntity::getTextbookId, textbookId));
    }

    @Override
    public Integer queryMaxUnitSort(Long textbookId) {
        List<LessonEntity> rows = lessonMapper.selectList(Wrappers.<LessonEntity>lambdaQuery()
                .select(LessonEntity::getUnitSort)
                .eq(LessonEntity::getTextbookId, textbookId)
                .orderByDesc(LessonEntity::getUnitSort)
                .last("LIMIT 1"));
        return rows.isEmpty() ? null : rows.get(0).getUnitSort();
    }

    @Override
    public LessonEntity queryFirstByUnit(Long textbookId, String unitName) {
        List<LessonEntity> rows = lessonMapper.selectList(Wrappers.<LessonEntity>lambdaQuery()
                .eq(LessonEntity::getTextbookId, textbookId)
                .eq(LessonEntity::getUnitName, unitName)
                .orderByAsc(LessonEntity::getUnitSort)
                .orderByAsc(LessonEntity::getId)
                .last("LIMIT 1"));
        return rows.isEmpty() ? null : rows.get(0);
    }
}
