package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 班级作业 Mapper。
 */
@Mapper
public interface AssignmentMapper extends BaseMapper<AssignmentEntity> {
}
