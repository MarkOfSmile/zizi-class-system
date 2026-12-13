package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekSummaryEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作业周汇总 Mapper。
 */
@Mapper
public interface AssignmentWeekSummaryMapper extends BaseMapper<AssignmentWeekSummaryEntity> {
}
