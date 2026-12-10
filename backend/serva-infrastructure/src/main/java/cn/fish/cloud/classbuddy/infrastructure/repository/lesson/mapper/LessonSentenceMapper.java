package cn.fish.cloud.classbuddy.infrastructure.repository.lesson.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 朗读课文句子表 Mapper。
 *
 * <p>不标注 {@code @Mapper}，统一由启动类 {@code @MapperScan} 注册。</p>
 */
public interface LessonSentenceMapper extends BaseMapper<LessonSentenceEntity> {
}
