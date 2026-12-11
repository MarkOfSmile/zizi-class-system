package cn.fish.cloud.classbuddy.infrastructure.repository.homework.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkWritingPhotoDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingPhotoEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper.HomeworkWritingPhotoMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业书写照片资源访问实现。
 */
@Repository
public class HomeworkWritingPhotoDbImpl implements HomeworkWritingPhotoDb {

    private final HomeworkWritingPhotoMapper homeworkWritingPhotoMapper;

    public HomeworkWritingPhotoDbImpl(HomeworkWritingPhotoMapper homeworkWritingPhotoMapper) {
        this.homeworkWritingPhotoMapper = homeworkWritingPhotoMapper;
    }

    @Override
    public List<HomeworkWritingPhotoEntity> queryByWriting(Long writingId) {
        return homeworkWritingPhotoMapper.selectList(Wrappers.<HomeworkWritingPhotoEntity>lambdaQuery()
                .eq(HomeworkWritingPhotoEntity::getWritingId, writingId)
                .orderByAsc(HomeworkWritingPhotoEntity::getSort)
                .orderByAsc(HomeworkWritingPhotoEntity::getId));
    }

    @Override
    public HomeworkWritingPhotoEntity queryById(Long id) {
        return id == null ? null : homeworkWritingPhotoMapper.selectById(id);
    }

    @Override
    public HomeworkWritingPhotoEntity add(HomeworkWritingPhotoEntity entity) {
        homeworkWritingPhotoMapper.insert(entity);
        return entity;
    }

    @Override
    public int remove(Long id) {
        return id == null ? 0 : homeworkWritingPhotoMapper.deleteById(id);
    }
}
