package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTeacherEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 班级协作教师 Mapper。
 */
@Mapper
public interface ClassTeacherMapper extends BaseMapper<ClassTeacherEntity> {
}
