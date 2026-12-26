package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 班级 Mapper。
 */
@Mapper
public interface ClassMapper extends BaseMapper<ClassEntity> {

    /**
     * 管理端班级分页：一次查询带出老师信息与成员统计。
     *
     * @param page    分页参数
     * @param keyword 班级名/老师手机号/老师昵称模糊关键字；为空时不过滤
     * @return 分页投影
     */
    @Select("""
            SELECT c.id, c.name, c.teacher_id, u.phone AS teacher_phone, u.nickname AS teacher_nickname,
                   c.invite_code, c.created_at,
                   (SELECT COUNT(*) FROM cs_class_member m
                     WHERE m.class_id = c.id AND m.deleted = 0) AS member_count,
                   (SELECT COUNT(*) FROM cs_class_member m
                     WHERE m.class_id = c.id AND m.joined = 1 AND m.deleted = 0) AS joined_count
            FROM cs_class c
            JOIN cs_user u ON u.id = c.teacher_id AND u.deleted = 0
            WHERE c.deleted = 0
              AND (CAST(#{keyword} AS VARCHAR) IS NULL
                   OR c.name LIKE ('%' || #{keyword} || '%')
                   OR u.phone LIKE ('%' || #{keyword} || '%')
                   OR u.nickname LIKE ('%' || #{keyword} || '%'))
            ORDER BY c.created_at DESC, c.id DESC
            """)
    IPage<ClassAdminRow> selectAdminPage(Page<ClassAdminRow> page, @Param("keyword") String keyword);

    /**
     * 按 id 查询管理端班级投影。
     *
     * @param id 班级 id
     * @return 分页投影；不存在或已删除返回 null
     */
    @Select("""
            SELECT c.id, c.name, c.teacher_id, u.phone AS teacher_phone, u.nickname AS teacher_nickname,
                   c.invite_code, c.created_at,
                   (SELECT COUNT(*) FROM cs_class_member m
                     WHERE m.class_id = c.id AND m.deleted = 0) AS member_count,
                   (SELECT COUNT(*) FROM cs_class_member m
                     WHERE m.class_id = c.id AND m.joined = 1 AND m.deleted = 0) AS joined_count
            FROM cs_class c
            JOIN cs_user u ON u.id = c.teacher_id AND u.deleted = 0
            WHERE c.id = #{id} AND c.deleted = 0
            """)
    ClassAdminRow selectAdminById(@Param("id") Long id);

    /**
     * 查询用户已加入（joined=1）的未删除班级名称。
     *
     * @param userId 用户 id
     * @return 班级名称列表（创建时间倒序）
     */
    @Select("""
            SELECT c.name
            FROM cs_class_member m
            JOIN cs_class c ON c.id = m.class_id AND c.deleted = 0
            WHERE m.user_id = #{userId} AND m.joined = 1 AND m.deleted = 0
            ORDER BY c.created_at DESC, c.id DESC
            """)
    List<String> selectStudentClassNames(@Param("userId") Long userId);

    /**
     * 查询用户任教（创建或协作）的未删除班级名称。
     *
     * @param userId 用户 id
     * @return 班级名称列表（创建时间倒序）
     */
    @Select("""
            SELECT c.name
            FROM cs_class c
            WHERE c.deleted = 0
              AND (c.teacher_id = #{userId}
                   OR EXISTS (SELECT 1 FROM cs_class_teacher ct
                               WHERE ct.class_id = c.id AND ct.user_id = #{userId}
                                 AND ct.deleted = 0))
            ORDER BY c.created_at DESC, c.id DESC
            """)
    List<String> selectTeacherClassNames(@Param("userId") Long userId);
}
