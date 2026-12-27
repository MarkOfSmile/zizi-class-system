package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTextbookEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper.ClassTextbookMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 班级课本关联资源访问实现。
 */
@Repository
public class ClassTextbookDbImpl implements ClassTextbookDb {

    private final ClassTextbookMapper classTextbookMapper;

    public ClassTextbookDbImpl(ClassTextbookMapper classTextbookMapper) {
        this.classTextbookMapper = classTextbookMapper;
    }

    @Override
    public List<ClassTextbookEntity> queryByClass(Long classId) {
        return classTextbookMapper.selectList(Wrappers.<ClassTextbookEntity>lambdaQuery()
                .eq(ClassTextbookEntity::getClassId, classId)
                .orderByAsc(ClassTextbookEntity::getCreatedAt)
                .orderByAsc(ClassTextbookEntity::getId));
    }

    @Override
    public List<ClassTextbookEntity> queryByClassIds(List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            return List.of();
        }
        return classTextbookMapper.selectList(Wrappers.<ClassTextbookEntity>lambdaQuery()
                .in(ClassTextbookEntity::getClassId, classIds)
                .orderByAsc(ClassTextbookEntity::getCreatedAt)
                .orderByAsc(ClassTextbookEntity::getId));
    }

    @Override
    public List<ClassTextbookEntity> queryAllActive() {
        return classTextbookMapper.selectList(Wrappers.<ClassTextbookEntity>lambdaQuery()
                .orderByAsc(ClassTextbookEntity::getId));
    }

    @Override
    public ClassTextbookEntity queryByClassAndTextbook(Long classId, Long textbookId) {
        if (classId == null || textbookId == null) {
            return null;
        }
        return classTextbookMapper.selectOne(Wrappers.<ClassTextbookEntity>lambdaQuery()
                .eq(ClassTextbookEntity::getClassId, classId)
                .eq(ClassTextbookEntity::getTextbookId, textbookId)
                .last("LIMIT 1"));
    }

    @Override
    public ClassTextbookEntity add(ClassTextbookEntity entity) {
        classTextbookMapper.insert(entity);
        return entity;
    }

    @Override
    public int removeByClass(Long classId) {
        if (classId == null) {
            return 0;
        }
        return classTextbookMapper.delete(Wrappers.<ClassTextbookEntity>lambdaQuery()
                .eq(ClassTextbookEntity::getClassId, classId));
    }

    @Override
    public int removeByTextbook(Long textbookId) {
        if (textbookId == null) {
            return 0;
        }
        return classTextbookMapper.delete(Wrappers.<ClassTextbookEntity>lambdaQuery()
                .eq(ClassTextbookEntity::getTextbookId, textbookId));
    }

    @Override
    public int removeByClassAndTextbook(Long classId, Long textbookId) {
        if (classId == null || textbookId == null) {
            return 0;
        }
        return classTextbookMapper.delete(Wrappers.<ClassTextbookEntity>lambdaQuery()
                .eq(ClassTextbookEntity::getClassId, classId)
                .eq(ClassTextbookEntity::getTextbookId, textbookId));
    }
}
