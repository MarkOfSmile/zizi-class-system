package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentOtherEntity;

import java.util.List;

/**
 * 作业其它任务提交资源访问接口。
 */
public interface AssignmentOtherDb {

    /**
     * 新增其它作业提交。
     *
     * @param entity 提交实体
     * @return 写入后的实体（含主键）
     */
    AssignmentOtherEntity add(AssignmentOtherEntity entity);

    /**
     * 更新其它作业提交。
     *
     * @param entity 提交实体
     * @return 影响行数
     */
    int update(AssignmentOtherEntity entity);

    /**
     * 按 id 查询其它作业提交。
     *
     * @param id 提交 id
     * @return 提交实体；不存在返回 null
     */
    AssignmentOtherEntity queryById(Long id);

    /**
     * 清空批改信息（人工分、批改时间、批改老师 id）。
     *
     * <p>updateById 默认忽略 null 字段，学生修改后回待批改需要显式置空。</p>
     *
     * @param id 提交 id
     * @return 影响行数
     */
    int clearGrade(Long id);

    /**
     * 查询某作业某学生的其它作业提交。
     *
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @return 提交实体；不存在返回 null
     */
    AssignmentOtherEntity queryByAssignmentAndUser(Long assignmentId, Long userId);

    /**
     * 查询某作业的全部其它作业提交。
     *
     * @param assignmentId 作业 id
     * @return 提交列表
     */
    List<AssignmentOtherEntity> queryByAssignment(Long assignmentId);

    /**
     * 查询某学生在多个作业下的其它作业提交。
     *
     * @param assignmentIds 作业 id 集合
     * @param userId        学生用户 id
     * @return 提交列表
     */
    List<AssignmentOtherEntity> queryByAssignmentsAndUser(List<Long> assignmentIds, Long userId);

    /**
     * 统计某作业指定状态的其它作业提交数。
     *
     * @param assignmentId 作业 id
     * @param status       状态：0 未提交，1 待批改，2 通过，3 不通过
     * @return 提交数
     */
    long countByAssignmentAndStatus(Long assignmentId, Integer status);
}
