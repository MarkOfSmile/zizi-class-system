package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;

import java.util.List;

/**
 * 作业目标班级资源访问接口。
 */
public interface AssignmentClassDb {

    /**
     * 新增目标关系。
     *
     * @param entity 关系实体
     * @return 写入后的实体（含主键）
     */
    AssignmentClassEntity add(AssignmentClassEntity entity);

    /**
     * 查询作业的全部目标班级。
     *
     * @param assignmentId 作业 id
     * @return 目标班级关系列表
     */
    List<AssignmentClassEntity> queryByAssignment(Long assignmentId);

    /**
     * 查询作业与班级的目标关系。
     *
     * @param assignmentId 作业 id
     * @param classId      班级 id
     * @return 关系实体；不存在返回 null
     */
    AssignmentClassEntity queryByAssignmentAndClass(Long assignmentId, Long classId);

    /**
     * 查询班级的全部作业关系。
     *
     * @param classId 班级 id
     * @return 关系列表
     */
    List<AssignmentClassEntity> queryByClass(Long classId);

    /**
     * 查询多个班级的全部作业关系。
     *
     * @param classIds 班级 id 集合
     * @return 关系列表（按关系 id 升序）；无数据返回空列表
     */
    List<AssignmentClassEntity> queryByClasses(List<Long> classIds);

    /**
     * 统计班级的作业关系数。
     *
     * @param classId 班级 id
     * @return 关系数
     */
    long countByClass(Long classId);

    /**
     * 逻辑删除班级的全部作业关系。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);

    /**
     * 逻辑删除作业的全部目标关系。
     *
     * @param assignmentId 作业 id
     * @return 影响行数
     */
    int removeByAssignment(Long assignmentId);

    /**
     * 查询多个作业涉及的班级 id（去重）。
     *
     * @param assignmentIds 作业 id 集合
     * @return 班级 id 列表；无数据返回空列表
     */
    List<Long> queryClassIdsByAssignmentIds(List<Long> assignmentIds);
}
