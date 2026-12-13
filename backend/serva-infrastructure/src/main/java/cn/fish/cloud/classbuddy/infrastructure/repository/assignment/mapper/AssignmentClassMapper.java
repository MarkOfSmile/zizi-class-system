package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作业目标班级 Mapper。
 */
@Mapper
public interface AssignmentClassMapper extends BaseMapper<AssignmentClassEntity> {
}
