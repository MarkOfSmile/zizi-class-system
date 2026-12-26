package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassJoinRequestDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassJoinRequestEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper.ClassJoinRequestMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 班级入班申请资源访问实现。
 */
@Repository
public class ClassJoinRequestDbImpl implements ClassJoinRequestDb {

    private final ClassJoinRequestMapper classJoinRequestMapper;

    public ClassJoinRequestDbImpl(ClassJoinRequestMapper classJoinRequestMapper) {
        this.classJoinRequestMapper = classJoinRequestMapper;
    }

    @Override
    public ClassJoinRequestEntity queryById(Long id) {
        return id == null ? null : classJoinRequestMapper.selectById(id);
    }

    @Override
    public List<ClassJoinRequestEntity> queryPendingByClass(Long classId) {
        return classJoinRequestMapper.selectList(Wrappers.<ClassJoinRequestEntity>lambdaQuery()
                .eq(ClassJoinRequestEntity::getClassId, classId)
                .eq(ClassJoinRequestEntity::getStatus, 0)
                .orderByAsc(ClassJoinRequestEntity::getCreatedAt)
                .orderByAsc(ClassJoinRequestEntity::getId));
    }

    @Override
    public ClassJoinRequestEntity queryPendingByClassAndUser(Long classId, Long userId) {
        if (classId == null || userId == null) {
            return null;
        }
        return classJoinRequestMapper.selectOne(Wrappers.<ClassJoinRequestEntity>lambdaQuery()
                .eq(ClassJoinRequestEntity::getClassId, classId)
                .eq(ClassJoinRequestEntity::getUserId, userId)
                .eq(ClassJoinRequestEntity::getStatus, 0)
                .last("LIMIT 1"));
    }

    @Override
    public List<ClassJoinRequestEntity> queryPendingByUser(Long userId) {
        return classJoinRequestMapper.selectList(Wrappers.<ClassJoinRequestEntity>lambdaQuery()
                .eq(ClassJoinRequestEntity::getUserId, userId)
                .eq(ClassJoinRequestEntity::getStatus, 0)
                .orderByDesc(ClassJoinRequestEntity::getCreatedAt)
                .orderByDesc(ClassJoinRequestEntity::getId));
    }

    @Override
    public ClassJoinRequestEntity add(ClassJoinRequestEntity entity) {
        classJoinRequestMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(ClassJoinRequestEntity entity) {
        return classJoinRequestMapper.updateById(entity);
    }

    @Override
    public int removeByClass(Long classId) {
        return classJoinRequestMapper.delete(Wrappers.<ClassJoinRequestEntity>lambdaQuery()
                .eq(ClassJoinRequestEntity::getClassId, classId));
    }

    @Override
    public int removeByUserId(Long userId) {
        if (userId == null) {
            return 0;
        }
        return classJoinRequestMapper.delete(Wrappers.<ClassJoinRequestEntity>lambdaQuery()
                .eq(ClassJoinRequestEntity::getUserId, userId));
    }

    @Override
    public int removePendingByClassAndUser(Long classId, Long userId) {
        if (classId == null || userId == null) {
            return 0;
        }
        return classJoinRequestMapper.delete(Wrappers.<ClassJoinRequestEntity>lambdaQuery()
                .eq(ClassJoinRequestEntity::getClassId, classId)
                .eq(ClassJoinRequestEntity::getUserId, userId)
                .eq(ClassJoinRequestEntity::getStatus, 0));
    }
}
