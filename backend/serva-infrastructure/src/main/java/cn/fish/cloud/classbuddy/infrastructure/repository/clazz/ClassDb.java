package cn.fish.cloud.classbuddy.infrastructure.repository.clazz;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;

import java.util.List;

/**
 * 班级资源访问接口：数据库访问的唯一出口。
 */
public interface ClassDb {

    /**
     * 按 id 查询未删除班级。
     *
     * @param id 班级 id
     * @return 班级实体；不存在返回 null
     */
    ClassEntity queryById(Long id);

    /**
     * 查询老师名下全部未删除班级。
     *
     * @param teacherId 老师用户 id
     * @return 班级列表（创建时间倒序）
     */
    List<ClassEntity> queryByTeacher(Long teacherId);

    /**
     * 查询全部未删除班级。
     *
     * @return 班级列表
     */
    List<ClassEntity> queryAllActive();

    /**
     * 统计老师名下未删除班级数。
     *
     * @param teacherId 老师用户 id
     * @return 班级数
     */
    long countByTeacher(Long teacherId);

    /**
     * 查询用户已加入（joined=1）的未删除班级名称。
     *
     * @param userId 用户 id
     * @return 班级名称列表（创建时间倒序）
     */
    List<String> queryStudentClassNames(Long userId);

    /**
     * 查询用户任教（创建或协作）的未删除班级名称。
     *
     * @param userId 用户 id
     * @return 班级名称列表（创建时间倒序）
     */
    List<String> queryTeacherClassNames(Long userId);

    /**
     * 按老师与名称查询未删除班级。
     *
     * @param teacherId 老师用户 id
     * @param name      班级名称
     * @return 班级实体；不存在返回 null
     */
    ClassEntity queryByTeacherAndName(Long teacherId, String name);

    /**
     * 按班级名称模糊搜索未删除班级，按创建时间倒序。
     *
     * @param keyword 班级名称关键字
     * @param limit   最大返回条数
     * @return 班级列表
     */
    List<ClassEntity> searchByName(String keyword, int limit);

    /**
     * 按邀请码查询未删除班级。
     *
     * @param inviteCode 邀请码
     * @return 班级实体；不存在返回 null
     */
    ClassEntity queryByInviteCode(String inviteCode);

    /**
     * 按 id 集合查询未删除班级。
     *
     * @param ids 班级 id 集合
     * @return 班级列表
     */
    List<ClassEntity> queryByIds(List<Long> ids);

    /**
     * 新增班级。
     *
     * @param entity 班级实体
     * @return 写入后的实体（含主键）
     */
    ClassEntity add(ClassEntity entity);

    /**
     * 更新班级。
     *
     * @param entity 班级实体
     * @return 影响行数
     */
    int update(ClassEntity entity);

    /**
     * 逻辑删除班级。
     *
     * @param id 班级 id
     * @return 影响行数
     */
    int remove(Long id);

    /**
     * 管理端班级分页查询。
     *
     * @param keyword  班级名/老师手机号/老师昵称模糊关键字，可为空
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页记录数
     * @return 分页投影
     */
    PageData<ClassAdminRow> queryAdminPage(String keyword, long pageNum, long pageSize);

    /**
     * 按 id 查询管理端班级投影。
     *
     * @param id 班级 id
     * @return 分页投影；不存在或已删除返回 null
     */
    ClassAdminRow queryAdminById(Long id);
}
