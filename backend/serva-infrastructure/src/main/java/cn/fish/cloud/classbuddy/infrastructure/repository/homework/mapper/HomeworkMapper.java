package cn.fish.cloud.classbuddy.infrastructure.repository.homework.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 作业 Mapper。
 */
@Mapper
public interface HomeworkMapper extends BaseMapper<HomeworkEntity> {

    /**
     * 分页查询学生可见的班级作业：目标班级匹配且发布时间不早于加入时间。
     *
     * @param classId  班级 id
     * @param joinedAt 成员加入时间
     * @param limit    每页条数
     * @param offset   偏移量
     * @return 作业列表（发布时间倒序）
     */
    @Select("""
            SELECT h.*
            FROM cs_homework h
            JOIN cs_homework_class hc ON hc.homework_id = h.id AND hc.deleted = 0
            WHERE hc.class_id = #{classId} AND h.deleted = 0 AND h.published_at >= #{joinedAt}
            ORDER BY h.published_at DESC, h.id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<HomeworkEntity> selectVisiblePage(@Param("classId") Long classId,
                                           @Param("joinedAt") LocalDateTime joinedAt,
                                           @Param("limit") long limit,
                                           @Param("offset") long offset);

    /**
     * 统计学生可见的班级作业数。
     *
     * @param classId  班级 id
     * @param joinedAt 成员加入时间
     * @return 作业数
     */
    @Select("""
            SELECT COUNT(1)
            FROM cs_homework h
            JOIN cs_homework_class hc ON hc.homework_id = h.id AND hc.deleted = 0
            WHERE hc.class_id = #{classId} AND h.deleted = 0 AND h.published_at >= #{joinedAt}
            """)
    long countVisible(@Param("classId") Long classId, @Param("joinedAt") LocalDateTime joinedAt);
}
