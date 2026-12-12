package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTeacherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTeacherEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper.ClassTeacherMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 班级协作教师资源访问实现。
 */
@Repository
public class ClassTeacherDbImpl implements ClassTeacherDb {

    private final ClassTeacherMapper classTeacherMapper;

    public ClassTeacherDbImpl(ClassTeacherMapper classTeacherMapper) {
        this.classTeacherMapper = classTeacherMapper;
    }

    @Override
    public ClassTeacherEntity queryByClassAndUser(Long classId, Long userId) {
        if (classId == null || userId == null) {
            return null;
        }
        return classTeacherMapper.selectOne(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getClassId, classId)
                .eq(ClassTeacherEntity::getUserId, userId)
                .last("LIMIT 1"));
    }

    @Override
    public List<ClassTeacherEntity> queryByClass(Long classId) {
        return classTeacherMapper.selectList(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getClassId, classId)
                .orderByAsc(ClassTeacherEntity::getCreatedAt)
                .orderByAsc(ClassTeacherEntity::getId));
    }

    @Override
    public List<ClassTeacherEntity> queryByUser(Long userId) {
        return classTeacherMapper.selectList(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getUserId, userId)
                .orderByDesc(ClassTeacherEntity::getCreatedAt)
                .orderByDesc(ClassTeacherEntity::getId));
    }

    @Override
    public long countByUser(Long userId) {
        Long count = classTeacherMapper.selectCount(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getUserId, userId));
        return count == null ? 0 : count;
    }

    @Override
    public long countByClass(Long classId) {
        Long count = classTeacherMapper.selectCount(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getClassId, classId));
        return count == null ? 0 : count;
    }

    @Override
    public ClassTeacherEntity add(ClassTeacherEntity entity) {
        classTeacherMapper.insert(entity);
        return entity;
    }

    @Override
    public int removeByClassAndUser(Long classId, Long userId) {
        if (classId == null || userId == null) {
            return 0;
        }
        return classTeacherMapper.delete(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getClassId, classId)
                .eq(ClassTeacherEntity::getUserId, userId));
    }

    @Override
    public int removeByClass(Long classId) {
        if (classId == null) {
            return 0;
        }
        return classTeacherMapper.delete(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getClassId, classId));
    }

    @Override
    public int removeByUser(Long userId) {
        if (userId == null) {
            return 0;
        }
        return classTeacherMapper.delete(Wrappers.<ClassTeacherEntity>lambdaQuery()
                .eq(ClassTeacherEntity::getUserId, userId));
    }
}
