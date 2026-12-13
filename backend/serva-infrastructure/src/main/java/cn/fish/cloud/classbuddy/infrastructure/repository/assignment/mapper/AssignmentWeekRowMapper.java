package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekRowEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作业周汇总学生行 Mapper。
 */
@Mapper
public interface AssignmentWeekRowMapper extends BaseMapper<AssignmentWeekRowEntity> {
}
