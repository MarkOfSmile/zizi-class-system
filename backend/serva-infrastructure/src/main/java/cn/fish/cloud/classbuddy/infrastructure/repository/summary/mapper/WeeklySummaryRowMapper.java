package cn.fish.cloud.classbuddy.infrastructure.repository.summary.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryRowEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 周汇总学生行 Mapper。
 */
@Mapper
public interface WeeklySummaryRowMapper extends BaseMapper<WeeklySummaryRowEntity> {
}
