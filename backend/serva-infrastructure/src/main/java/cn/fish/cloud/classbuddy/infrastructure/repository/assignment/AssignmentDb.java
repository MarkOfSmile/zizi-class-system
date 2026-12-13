package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 班级作业资源访问接口：数据库访问的唯一出口。
 */
public interface AssignmentDb {

    /**
     * 按 id 查询未删除作业。
     *
     * @param id 作业 id
     * @return 作业实体；不存在返回 null
     */
    AssignmentEntity queryById(Long id);

    /**
     * 按 id 集合查询未删除作业。
     *
     * @param ids 作业 id 集合
     * @return 作业列表
     */
    List<AssignmentEntity> queryByIds(List<Long> ids);

    /**
     * 查询老师某时间段发布的作业。
     *
     * @param teacherId 老师用户 id
     * @param start     起始发布时间（含）
     * @param end       结束发布时间（不含）
     * @return 作业列表
     */
    List<AssignmentEntity> queryByTeacherPublishedBetween(Long teacherId, LocalDateTime start, LocalDateTime end);

    /**
     * 查询某时间段发布的全部作业。
     *
     * @param start 起始发布时间（含）
     * @param end   结束发布时间（不含）
     * @return 作业列表
     */
    List<AssignmentEntity> queryByPublishedBetween(LocalDateTime start, LocalDateTime end);

    /**
     * 新增作业。
     *
     * @param entity 作业实体
     * @return 写入后的实体（含主键）
     */
    AssignmentEntity add(AssignmentEntity entity);

    /**
     * 更新作业。
     *
     * @param entity 作业实体
     * @return 影响行数
     */
    int update(AssignmentEntity entity);
}
