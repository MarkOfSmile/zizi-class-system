package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 班级成员 Mapper。
 */
@Mapper
public interface ClassMemberMapper extends BaseMapper<ClassMemberEntity> {

    /**
     * 条件认领占位姓名：仅当成员待加入且未被认领时绑定用户。
     *
     * @param memberId    成员 id
     * @param classId     班级 id
     * @param userId      学生用户 id
     * @param displayName 认领后的显示姓名
     * @param nameSort    姓名排序键
     * @param joinedAt    加入时间
     * @return 影响行数
     */
    @Update("""
            UPDATE cs_class_member
            SET user_id = #{userId}, display_name = #{displayName}, name_sort = #{nameSort},
                joined = 1, joined_at = #{joinedAt}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{memberId} AND class_id = #{classId} AND deleted = 0
              AND joined = 0 AND user_id IS NULL
            """)
    int claim(@Param("memberId") Long memberId,
              @Param("classId") Long classId,
              @Param("userId") Long userId,
              @Param("displayName") String displayName,
              @Param("nameSort") String nameSort,
              @Param("joinedAt") LocalDateTime joinedAt);
}
