package cn.fish.cloud.classbuddy.infrastructure.repository.clazz;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 班级成员资源访问接口：数据库访问的唯一出口。
 */
public interface ClassMemberDb {

    /**
     * 按 id 查询未删除成员。
     *
     * @param id 成员 id
     * @return 成员实体；不存在返回 null
     */
    ClassMemberEntity queryById(Long id);

    /**
     * 查询班级全部未删除成员，按姓名排序键升序。
     *
     * @param classId 班级 id
     * @return 成员列表
     */
    List<ClassMemberEntity> queryByClass(Long classId);

    /**
     * 查询班级内指定用户的未删除成员。
     *
     * @param classId 班级 id
     * @param userId  用户 id
     * @return 成员实体；不存在返回 null
     */
    ClassMemberEntity queryByClassAndUser(Long classId, Long userId);

    /**
     * 查询用户已加入（joined=1）的未删除成员。
     *
     * @param userId 用户 id
     * @return 成员列表
     */
    List<ClassMemberEntity> queryJoinedByUser(Long userId);

    /**
     * 统计班级未删除成员数（含占位）。
     *
     * @param classId 班级 id
     * @return 成员数
     */
    long countByClass(Long classId);

    /**
     * 新增成员。
     *
     * @param entity 成员实体
     * @return 写入后的实体（含主键）
     */
    ClassMemberEntity add(ClassMemberEntity entity);

    /**
     * 更新成员。
     *
     * @param entity 成员实体
     * @return 影响行数
     */
    int update(ClassMemberEntity entity);

    /**
     * 逻辑删除成员。
     *
     * @param id 成员 id
     * @return 影响行数
     */
    int remove(Long id);

    /**
     * 逻辑删除班级全部成员（删除班级时使用）。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);

    /**
     * 逻辑删除用户全部班级成员关系（删除用户时使用）。
     *
     * @param userId 用户 id
     * @return 影响行数
     */
    int removeByUserId(Long userId);

    /**
     * 条件认领占位姓名。
     *
     * @param memberId    成员 id
     * @param classId     班级 id
     * @param userId      学生用户 id
     * @param displayName 认领后的显示姓名
     * @param nameSort    姓名排序键
     * @param joinedAt    加入时间
     * @return 影响行数；0 表示已被认领或状态不匹配
     */
    int claim(Long memberId, Long classId, Long userId, String displayName, String nameSort,
              LocalDateTime joinedAt);
}
