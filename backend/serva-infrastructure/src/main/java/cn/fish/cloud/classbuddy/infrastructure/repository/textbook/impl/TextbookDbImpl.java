package cn.fish.cloud.classbuddy.infrastructure.repository.textbook.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.TextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.mapper.TextbookMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 朗读课本资源访问实现。
 */
@Repository
public class TextbookDbImpl implements TextbookDb {

    private final TextbookMapper textbookMapper;

    public TextbookDbImpl(TextbookMapper textbookMapper) {
        this.textbookMapper = textbookMapper;
    }

    @Override
    public List<TextbookEntity> queryAll() {
        return textbookMapper.selectList(Wrappers.<TextbookEntity>lambdaQuery()
                .orderByAsc(TextbookEntity::getGrade)
                .orderByAsc(TextbookEntity::getSemester)
                .orderByAsc(TextbookEntity::getId));
    }

    @Override
    public TextbookEntity queryById(Long id) {
        return textbookMapper.selectById(id);
    }

    @Override
    public List<TextbookEntity> queryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return textbookMapper.selectBatchIds(ids);
    }

    @Override
    public TextbookEntity queryByGradeSemester(Integer grade, Integer semester) {
        return textbookMapper.selectOne(Wrappers.<TextbookEntity>lambdaQuery()
                .eq(TextbookEntity::getGrade, grade)
                .eq(TextbookEntity::getSemester, semester));
    }

    @Override
    public TextbookEntity add(TextbookEntity entity) {
        textbookMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(TextbookEntity entity) {
        return textbookMapper.updateById(entity);
    }

    @Override
    public int remove(Long id) {
        return textbookMapper.deleteById(id);
    }
}
