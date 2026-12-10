package cn.fish.cloud.classbuddy.infrastructure.repository.note.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.note.entity.NoteEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 示例笔记表 Mapper。
 *
 * <p>不标注 {@code @Mapper}，统一由启动类 {@code @MapperScan} 注册。</p>
 */
public interface NoteMapper extends BaseMapper<NoteEntity> {
}
