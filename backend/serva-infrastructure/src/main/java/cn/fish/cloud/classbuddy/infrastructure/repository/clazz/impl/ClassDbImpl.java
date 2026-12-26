package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper.ClassMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 班级资源访问实现。
 */
@Repository
public class ClassDbImpl implements ClassDb {

    private final ClassMapper classMapper;

    public ClassDbImpl(ClassMapper classMapper) {
        this.classMapper = classMapper;
    }

    @Override
    public ClassEntity queryById(Long id) {
        return id == null ? null : classMapper.selectById(id);
    }

    @Override
    public List<ClassEntity> queryByTeacher(Long teacherId) {
        return classMapper.selectList(Wrappers.<ClassEntity>lambdaQuery()
                .eq(ClassEntity::getTeacherId, teacherId)
                .orderByDesc(ClassEntity::getCreatedAt));
    }

    @Override
    public List<ClassEntity> queryAllActive() {
        return classMapper.selectList(Wrappers.<ClassEntity>lambdaQuery());
    }

    @Override
    public long countByTeacher(Long teacherId) {
        Long count = classMapper.selectCount(Wrappers.<ClassEntity>lambdaQuery()
                .eq(ClassEntity::getTeacherId, teacherId));
        return count == null ? 0 : count;
    }

    @Override
    public List<String> queryStudentClassNames(Long userId) {
        return userId == null ? List.of() : classMapper.selectStudentClassNames(userId);
    }

    @Override
    public List<String> queryTeacherClassNames(Long userId) {
        return userId == null ? List.of() : classMapper.selectTeacherClassNames(userId);
    }

    @Override
    public ClassEntity queryByTeacherAndName(Long teacherId, String name) {
        return classMapper.selectOne(Wrappers.<ClassEntity>lambdaQuery()
                .eq(ClassEntity::getTeacherId, teacherId)
                .eq(ClassEntity::getName, name)
                .last("LIMIT 1"));
    }

    @Override
    public List<ClassEntity> searchByName(String keyword, int limit) {
        if (keyword == null || keyword.isBlank() || limit <= 0) {
            return List.of();
        }
        return classMapper.selectList(Wrappers.<ClassEntity>lambdaQuery()
                .like(ClassEntity::getName, keyword.trim())
                .orderByDesc(ClassEntity::getCreatedAt)
                .orderByDesc(ClassEntity::getId)
                .last("LIMIT " + limit));
    }

    @Override
    public ClassEntity queryByInviteCode(String inviteCode) {
        return classMapper.selectOne(Wrappers.<ClassEntity>lambdaQuery()
                .eq(ClassEntity::getInviteCode, inviteCode)
                .last("LIMIT 1"));
    }

    @Override
    public List<ClassEntity> queryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return classMapper.selectList(Wrappers.<ClassEntity>lambdaQuery().in(ClassEntity::getId, ids));
    }

    @Override
    public ClassEntity add(ClassEntity entity) {
        classMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(ClassEntity entity) {
        return classMapper.updateById(entity);
    }

    @Override
    public int remove(Long id) {
        return id == null ? 0 : classMapper.deleteById(id);
    }

    @Override
    public PageData<ClassAdminRow> queryAdminPage(String keyword, long pageNum, long pageSize) {
        IPage<ClassAdminRow> result = classMapper.selectAdminPage(new Page<>(pageNum, pageSize), keyword);
        return PageData.of(result.getRecords(), result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Override
    public ClassAdminRow queryAdminById(Long id) {
        return id == null ? null : classMapper.selectAdminById(id);
    }
}
