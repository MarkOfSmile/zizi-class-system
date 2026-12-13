package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentRecordingEntity;

import java.util.List;

/**
 * 作业读/背录音结果资源访问接口。
 */
public interface AssignmentRecordingDb {

    /**
     * 新增录音结果。
     *
     * @param entity 录音结果实体
     * @return 写入后的实体（含主键）
     */
    AssignmentRecordingEntity add(AssignmentRecordingEntity entity);

    /**
     * 更新录音结果（如老师改总分）。
     *
     * @param entity 录音结果实体
     * @return 影响行数
     */
    int update(AssignmentRecordingEntity entity);

    /**
     * 按 id 查询录音结果。
     *
     * @param id 录音结果 id
     * @return 录音结果实体；不存在返回 null
     */
    AssignmentRecordingEntity queryById(Long id);

    /**
     * 查询某作业某学生的全部录音结果。
     *
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @return 录音结果列表
     */
    List<AssignmentRecordingEntity> queryByAssignmentAndUser(Long assignmentId, Long userId);

    /**
     * 查询某板块某学生某模式的录音结果，最近提交在前。
     *
     * @param sectionId 作业板块快照 id
     * @param userId    学生用户 id
     * @param mode      模式：1 读，2 背
     * @return 录音结果列表
     */
    List<AssignmentRecordingEntity> queryBySectionAndUser(Long sectionId, Long userId, Integer mode);

    /**
     * 查询某作业某学生某模式的录音结果，最近提交在前。
     *
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @param mode         模式：1 读，2 背
     * @return 录音结果列表
     */
    List<AssignmentRecordingEntity> queryByAssignmentAndUserAndMode(Long assignmentId, Long userId, Integer mode);

    /**
     * 查询某作业的全部录音结果。
     *
     * @param assignmentId 作业 id
     * @return 录音结果列表
     */
    List<AssignmentRecordingEntity> queryByAssignment(Long assignmentId);

    /**
     * 统计某板块某学生某模式下当前总分不低于给定分数的录音数。
     *
     * <p>老师改分优先：存在 teacher_score 时按它比较，否则按 system_score 比较。</p>
     *
     * @param sectionId 作业板块快照 id
     * @param userId    学生用户 id
     * @param mode      模式：1 读，2 背
     * @param minScore  分数线（0~100）
     * @return 有效录音数
     */
    long countBySectionAndUserAndMinScore(Long sectionId, Long userId, Integer mode, Integer minScore);
}
