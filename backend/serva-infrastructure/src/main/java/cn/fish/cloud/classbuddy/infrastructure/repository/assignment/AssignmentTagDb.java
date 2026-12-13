package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentTagEntity;

import java.util.List;

/**
 * 作业统计标签资源访问接口。
 */
public interface AssignmentTagDb {

    /**
     * 新增标签。
     *
     * @param entity 标签实体
     * @return 写入后的实体（含主键）
     */
    AssignmentTagEntity add(AssignmentTagEntity entity);

    /**
     * 查询作业的全部标签，按顺序升序。
     *
     * @param assignmentId 作业 id
     * @return 标签列表
     */
    List<AssignmentTagEntity> queryByAssignment(Long assignmentId);

    /**
     * 逻辑删除作业的全部标签。
     *
     * @param assignmentId 作业 id
     * @return 影响行数
     */
    int removeByAssignment(Long assignmentId);
}
