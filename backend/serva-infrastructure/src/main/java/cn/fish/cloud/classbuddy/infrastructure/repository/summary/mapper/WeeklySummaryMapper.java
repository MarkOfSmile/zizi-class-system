package cn.fish.cloud.classbuddy.infrastructure.repository.summary.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 周汇总 Mapper。
 */
@Mapper
public interface WeeklySummaryMapper extends BaseMapper<WeeklySummaryEntity> {
}
