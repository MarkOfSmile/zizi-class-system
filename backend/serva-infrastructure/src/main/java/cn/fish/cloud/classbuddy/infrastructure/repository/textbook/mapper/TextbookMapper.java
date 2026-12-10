package cn.fish.cloud.classbuddy.infrastructure.repository.textbook.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 朗读课本表 Mapper。
 *
 * <p>不标注 {@code @Mapper}，统一由启动类 {@code @MapperScan} 注册。</p>
 */
public interface TextbookMapper extends BaseMapper<TextbookEntity> {
}
