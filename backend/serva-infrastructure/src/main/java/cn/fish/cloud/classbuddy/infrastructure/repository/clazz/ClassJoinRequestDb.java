package cn.fish.cloud.classbuddy.infrastructure.repository.clazz;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassJoinRequestEntity;

import java.util.List;

/**
 * 班级入班申请资源访问接口：数据库访问的唯一出口。
 */
public interface ClassJoinRequestDb {

    /**
     * 按 id 查询未删除申请。
     *
     * @param id 申请 id
     * @return 申请实体；不存在返回 null
     */
    ClassJoinRequestEntity queryById(Long id);

    /**
     * 查询班级全部待处理申请，按申请时间升序。
     *
     * @param classId 班级 id
     * @return 申请列表
     */
    List<ClassJoinRequestEntity> queryPendingByClass(Long classId);

    /**
     * 查询学生在指定班级的待处理申请。
     *
     * @param classId 班级 id
     * @param userId  学生用户 id
     * @return 申请实体；不存在返回 null
     */
    ClassJoinRequestEntity queryPendingByClassAndUser(Long classId, Long userId);

    /**
     * 查询学生全部待处理申请，按申请时间倒序。
     *
     * @param userId 学生用户 id
     * @return 申请列表
     */
    List<ClassJoinRequestEntity> queryPendingByUser(Long userId);

    /**
     * 新增入班申请。
     *
     * @param entity 申请实体
     * @return 写入后的实体（含主键）
     */
    ClassJoinRequestEntity add(ClassJoinRequestEntity entity);

    /**
     * 更新入班申请。
     *
     * @param entity 申请实体
     * @return 影响行数
     */
    int update(ClassJoinRequestEntity entity);

    /**
     * 逻辑删除班级全部入班申请（删除班级时使用）。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);

    /**
     * 逻辑删除用户全部入班申请（删除用户时使用）。
     *
     * @param userId 用户 id
     * @return 影响行数
     */
    int removeByUserId(Long userId);

    /**
     * 逻辑删除学生在指定班级的待处理申请（直接加入班级时清理）。
     *
     * @param classId 班级 id
     * @param userId  学生用户 id
     * @return 影响行数
     */
    int removePendingByClassAndUser(Long classId, Long userId);
}
