package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 班级 Mapper。
 */
@Mapper
public interface ClassMapper extends BaseMapper<ClassEntity> {
}
