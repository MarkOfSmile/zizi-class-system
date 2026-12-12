package cn.fish.cloud.classbuddy.infrastructure.repository.clazz;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTeacherEntity;

import java.util.List;

/**
 * 班级协作教师资源访问接口：数据库访问的唯一出口。
 */
public interface ClassTeacherDb {

    /**
     * 查询班级内指定教师的协作关系。
     *
     * @param classId 班级 id
     * @param userId  教师用户 id
     * @return 协作关系；不存在返回 null
     */
    ClassTeacherEntity queryByClassAndUser(Long classId, Long userId);

    /**
     * 查询班级全部协作教师，按创建时间升序。
     *
     * @param classId 班级 id
     * @return 协作关系列表
     */
    List<ClassTeacherEntity> queryByClass(Long classId);

    /**
     * 查询教师参与协作的全部班级关系。
     *
     * @param userId 教师用户 id
     * @return 协作关系列表（创建时间倒序）
     */
    List<ClassTeacherEntity> queryByUser(Long userId);

    /**
     * 统计教师参与的协作班级数。
     *
     * @param userId 教师用户 id
     * @return 协作班级数
     */
    long countByUser(Long userId);

    /**
     * 统计班级协作教师数。
     *
     * @param classId 班级 id
     * @return 协作教师数
     */
    long countByClass(Long classId);

    /**
     * 新增协作教师。
     *
     * @param entity 协作关系
     * @return 写入后的实体（含主键）
     */
    ClassTeacherEntity add(ClassTeacherEntity entity);

    /**
     * 逻辑删除班级内指定协作教师。
     *
     * @param classId 班级 id
     * @param userId  教师用户 id
     * @return 影响行数
     */
    int removeByClassAndUser(Long classId, Long userId);

    /**
     * 逻辑删除班级全部协作教师（删除班级时使用）。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);

    /**
     * 逻辑删除教师全部协作关系（删除用户时使用）。
     *
     * @param userId 教师用户 id
     * @return 影响行数
     */
    int removeByUser(Long userId);
}
