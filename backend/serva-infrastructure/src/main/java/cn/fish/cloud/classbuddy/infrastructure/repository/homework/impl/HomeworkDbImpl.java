package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 作业资源访问实现。
 */
@Repository
public class HomeworkDbImpl implements HomeworkDb {

    private final HomeworkMapper homeworkMapper;

    public HomeworkDbImpl(HomeworkMapper homeworkMapper) {
        this.homeworkMapper = homeworkMapper;
    }

    @Override
    public HomeworkEntity queryById(Long id) {
        return id == null ? null : homeworkMapper.selectById(id);
    }

    @Override
    public List<HomeworkEntity> queryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return homeworkMapper.selectList(Wrappers.<HomeworkEntity>lambdaQuery().in(HomeworkEntity::getId, ids));
    }

    @Override
    public List<HomeworkEntity> queryByTeacherPublishedBetween(Long teacherId, LocalDateTime start,
                                                               LocalDateTime end) {
        return homeworkMapper.selectList(Wrappers.<HomeworkEntity>lambdaQuery()
                .eq(HomeworkEntity::getTeacherId, teacherId)
                .ge(HomeworkEntity::getPublishedAt, start)
                .lt(HomeworkEntity::getPublishedAt, end)
                .orderByAsc(HomeworkEntity::getPublishedAt));
    }

    @Override
    public List<HomeworkEntity> queryVisiblePage(Long classId, LocalDateTime joinedAt, long pageNum,
                                                  long pageSize) {
        return homeworkMapper.selectVisiblePage(classId, joinedAt, pageSize, (pageNum - 1) * pageSize);
    }

    @Override
    public long countVisible(Long classId, LocalDateTime joinedAt) {
        return homeworkMapper.countVisible(classId, joinedAt);
    }

    @Override
    public HomeworkEntity add(HomeworkEntity entity) {
        homeworkMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(HomeworkEntity entity) {
        return homeworkMapper.updateById(entity);
    }
}
