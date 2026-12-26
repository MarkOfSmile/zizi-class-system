package cn.fish.cloud.classbuddy.infrastructure.repository.user.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户表 Mapper。
 *
 * <p>不标注 {@code @Mapper}，统一由启动类 {@code @MapperScan} 注册。</p>
 */
public interface UserMapper extends BaseMapper<UserEntity> {

    /**
     * 管理端用户分页：一次查询带出任教班级数与已加入班级数。
     *
     * @param page    分页参数
     * @param keyword 手机号/昵称模糊关键字；为空时不过滤
     * @return 分页投影
     */
    @Select("""
            SELECT u.id, u.phone, u.nickname, u.is_admin, u.is_teacher, u.created_at,
                   (SELECT STRING_AGG(DISTINCT m.display_name, '、')
                      FROM cs_class_member m
                     WHERE m.user_id = u.id AND m.joined = 1 AND m.deleted = 0) AS member_names,
                   (SELECT COUNT(*) FROM cs_class c
                     WHERE c.deleted = 0
                       AND (c.teacher_id = u.id
                            OR EXISTS (SELECT 1 FROM cs_class_teacher ct
                                        WHERE ct.class_id = c.id AND ct.user_id = u.id
                                          AND ct.deleted = 0))) AS teacher_class_count,
                   (SELECT COUNT(*) FROM cs_class_member m
                     WHERE m.user_id = u.id AND m.joined = 1 AND m.deleted = 0) AS student_class_count
            FROM cs_user u
            WHERE u.deleted = 0
              AND (CAST(#{keyword} AS VARCHAR) IS NULL
                   OR u.phone LIKE ('%' || #{keyword} || '%')
                   OR u.nickname LIKE ('%' || #{keyword} || '%')
                   OR EXISTS (SELECT 1 FROM cs_class_member m
                               WHERE m.user_id = u.id AND m.joined = 1 AND m.deleted = 0
                                 AND m.display_name LIKE ('%' || #{keyword} || '%')))
            ORDER BY u.created_at DESC, u.id DESC
            """)
    IPage<UserAdminRow> selectAdminPage(Page<UserAdminRow> page, @Param("keyword") String keyword);

    /**
     * 按 id 查询管理端用户投影。
     *
     * @param id 用户 id
     * @return 分页投影；不存在或已删除返回 null
     */
    @Select("""
            SELECT u.id, u.phone, u.nickname, u.is_admin, u.is_teacher, u.created_at,
                   (SELECT STRING_AGG(DISTINCT m.display_name, '、')
                      FROM cs_class_member m
                     WHERE m.user_id = u.id AND m.joined = 1 AND m.deleted = 0) AS member_names,
                   (SELECT COUNT(*) FROM cs_class c
                     WHERE c.deleted = 0
                       AND (c.teacher_id = u.id
                            OR EXISTS (SELECT 1 FROM cs_class_teacher ct
                                        WHERE ct.class_id = c.id AND ct.user_id = u.id
                                          AND ct.deleted = 0))) AS teacher_class_count,
                   (SELECT COUNT(*) FROM cs_class_member m
                     WHERE m.user_id = u.id AND m.joined = 1 AND m.deleted = 0) AS student_class_count
            FROM cs_user u
            WHERE u.id = #{id} AND u.deleted = 0
            """)
    UserAdminRow selectAdminById(@Param("id") Long id);

    /**
     * 按手机号查询用户，包含已逻辑删除记录，用于停用账号识别。
     *
     * @param phone 手机号
     * @return 用户实体；不存在返回 null
     */
    @Select("SELECT * FROM cs_user WHERE phone = #{phone} LIMIT 1")
    UserEntity selectByPhoneIncludingDeleted(@Param("phone") String phone);
}
