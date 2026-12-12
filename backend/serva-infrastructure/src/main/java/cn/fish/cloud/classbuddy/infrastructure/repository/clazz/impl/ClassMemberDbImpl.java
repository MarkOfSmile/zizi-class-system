package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper.ClassMemberMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 班级成员资源访问实现。
 */
@Repository
public class ClassMemberDbImpl implements ClassMemberDb {

    private final ClassMemberMapper classMemberMapper;

    public ClassMemberDbImpl(ClassMemberMapper classMemberMapper) {
        this.classMemberMapper = classMemberMapper;
    }

    @Override
    public ClassMemberEntity queryById(Long id) {
        return id == null ? null : classMemberMapper.selectById(id);
    }

    @Override
    public List<ClassMemberEntity> queryByClass(Long classId) {
        return classMemberMapper.selectList(Wrappers.<ClassMemberEntity>lambdaQuery()
                .eq(ClassMemberEntity::getClassId, classId)
                .orderByAsc(ClassMemberEntity::getNameSort)
                .orderByAsc(ClassMemberEntity::getId));
    }

    @Override
    public ClassMemberEntity queryByClassAndUser(Long classId, Long userId) {
        if (classId == null || userId == null) {
            return null;
        }
        return classMemberMapper.selectOne(Wrappers.<ClassMemberEntity>lambdaQuery()
                .eq(ClassMemberEntity::getClassId, classId)
                .eq(ClassMemberEntity::getUserId, userId)
                .last("LIMIT 1"));
    }

    @Override
    public List<ClassMemberEntity> queryJoinedByUser(Long userId) {
        return classMemberMapper.selectList(Wrappers.<ClassMemberEntity>lambdaQuery()
                .eq(ClassMemberEntity::getUserId, userId)
                .eq(ClassMemberEntity::getJoined, 1)
                .orderByAsc(ClassMemberEntity::getJoinedAt)
                .orderByAsc(ClassMemberEntity::getId));
    }

    @Override
    public long countByClass(Long classId) {
        Long count = classMemberMapper.selectCount(Wrappers.<ClassMemberEntity>lambdaQuery()
                .eq(ClassMemberEntity::getClassId, classId));
        return count == null ? 0 : count;
    }

    @Override
    public ClassMemberEntity add(ClassMemberEntity entity) {
        classMemberMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(ClassMemberEntity entity) {
        return classMemberMapper.updateById(entity);
    }

    @Override
    public int remove(Long id) {
        return id == null ? 0 : classMemberMapper.deleteById(id);
    }

    @Override
    public int removeByClass(Long classId) {
        return classMemberMapper.delete(Wrappers.<ClassMemberEntity>lambdaQuery()
                .eq(ClassMemberEntity::getClassId, classId));
    }

    @Override
    public int removeByUserId(Long userId) {
        if (userId == null) {
            return 0;
        }
        return classMemberMapper.delete(Wrappers.<ClassMemberEntity>lambdaQuery()
                .eq(ClassMemberEntity::getUserId, userId));
    }

    @Override
    public int claim(Long memberId, Long classId, Long userId, String displayName, String nameSort,
                     LocalDateTime joinedAt) {
        return classMemberMapper.claim(memberId, classId, userId, displayName, nameSort, joinedAt);
    }
}
