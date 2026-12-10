package cn.fish.cloud.classbuddy.infrastructure.repository.note.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.note.NoteDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.note.entity.NoteEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.note.mapper.NoteMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Repository;

/**
 * 示例笔记资源访问实现。
 */
@Repository
public class NoteDbImpl implements NoteDb {

    private final NoteMapper noteMapper;

    public NoteDbImpl(NoteMapper noteMapper) {
        this.noteMapper = noteMapper;
    }

    @Override
    public PageData<NoteEntity> queryPage(Long userId, long pageNum, long pageSize) {
        Page<NoteEntity> page = new Page<>(pageNum, pageSize);
        Page<NoteEntity> result = noteMapper.selectPage(page,
                Wrappers.<NoteEntity>lambdaQuery()
                        .eq(NoteEntity::getUserId, userId)
                        .orderByDesc(NoteEntity::getCreatedAt));
        return PageData.of(result.getRecords(), result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Override
    public NoteEntity queryById(Long id) {
        return noteMapper.selectById(id);
    }

    @Override
    public NoteEntity add(NoteEntity entity) {
        noteMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(NoteEntity entity) {
        return noteMapper.updateById(entity);
    }

    @Override
    public int remove(Long id) {
        return noteMapper.deleteById(id);
    }
}
