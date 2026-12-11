package cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkSentenceResultEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作业逐句评测结果 Mapper。
 */
@Mapper
public interface HomeworkSentenceResultMapper extends BaseMapper<HomeworkSentenceResultEntity> {
}
