package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;

import java.util.List;

/**
 * 作业板块快照资源访问接口。
 */
public interface AssignmentSectionDb {

    /**
     * 新增板块快照。
     *
     * @param entity 板块快照实体
     * @return 写入后的实体（含主键）
     */
    AssignmentSectionEntity add(AssignmentSectionEntity entity);

    /**
     * 批量新增板块快照。
     *
     * @param entities 板块快照列表
     * @return 写入条数
     */
    int addBatch(List<AssignmentSectionEntity> entities);

    /**
     * 查询作业的板块快照，按作业内顺序升序。
     *
     * @param assignmentId 作业 id
     * @return 板块快照列表
     */
    List<AssignmentSectionEntity> queryByAssignment(Long assignmentId);

    /**
     * 查询多个作业的板块快照。
     *
     * @param assignmentIds 作业 id 集合
     * @return 板块快照列表（按作业 id、顺序升序）
     */
    List<AssignmentSectionEntity> queryByAssignments(List<Long> assignmentIds);

    /**
     * 按 id 集合查询板块快照。
     *
     * @param ids 板块快照 id 集合
     * @return 板块快照列表
     */
    List<AssignmentSectionEntity> queryByIds(List<Long> ids);

    /**
     * 批量更新板块快照。
     *
     * @param entities 板块快照列表
     * @return 影响行数
     */
    int updateBatch(List<AssignmentSectionEntity> entities);

    /**
     * 逻辑删除单个板块快照。
     *
     * @param id 板块快照 id
     * @return 影响行数
     */
    int remove(Long id);

    /**
     * 逻辑删除作业的全部板块快照。
     *
     * @param assignmentId 作业 id
     * @return 影响行数
     */
    int removeByAssignment(Long assignmentId);

    /**
     * 统计作业的板块快照数。
     *
     * @param assignmentId 作业 id
     * @return 板块数
     */
    long countByAssignment(Long assignmentId);
}
