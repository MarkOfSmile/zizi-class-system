package cn.fish.cloud.classbuddy.infrastructure.repository.reading.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.ReadingRecordDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordAggregateRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.mapper.ReadingRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 朗读练习记录资源访问实现。
 */
@Repository
public class ReadingRecordDbImpl implements ReadingRecordDb {

    private final ReadingRecordMapper readingRecordMapper;

    public ReadingRecordDbImpl(ReadingRecordMapper readingRecordMapper) {
        this.readingRecordMapper = readingRecordMapper;
    }

    @Override
    public ReadingRecordEntity add(ReadingRecordEntity entity) {
        readingRecordMapper.insert(entity);
        return entity;
    }

    @Override
    public ReadingRecordEntity queryById(Long id) {
        return readingRecordMapper.selectById(id);
    }

    @Override
    public PageData<ReadingRecordEntity> queryPage(Long userId, Long lessonId, long pageNum, long pageSize) {
        Page<ReadingRecordEntity> page = new Page<>(pageNum, pageSize);
        Page<ReadingRecordEntity> result = readingRecordMapper.selectPage(page,
                Wrappers.<ReadingRecordEntity>lambdaQuery()
                        .eq(ReadingRecordEntity::getUserId, userId)
                        .eq(ReadingRecordEntity::getLessonId, lessonId)
                        .orderByDesc(ReadingRecordEntity::getPracticedAt)
                        .orderByDesc(ReadingRecordEntity::getId));
        return PageData.of(result.getRecords(), result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Override
    public List<ReadingRecordAggregateRow> aggregateByUser(Long userId) {
        return readingRecordMapper.aggregateByUser(userId);
    }
}
