package cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作业书写任务 Mapper。
 */
@Mapper
public interface HomeworkWritingMapper extends BaseMapper<HomeworkWritingEntity> {
}
