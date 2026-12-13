package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekRowEntity;

import java.util.List;

/**
 * 作业周汇总学生行资源访问接口。
 */
public interface AssignmentWeekRowDb {

    /**
     * 新增学生行。
     *
     * @param entity 学生行实体
     * @return 写入后的实体（含主键）
     */
    AssignmentWeekRowEntity add(AssignmentWeekRowEntity entity);

    /**
     * 批量新增学生行。
     *
     * @param entities 学生行列表
     * @return 写入条数
     */
    int addBatch(List<AssignmentWeekRowEntity> entities);

    /**
     * 查询周汇总的全部学生行，按学生行排序升序。
     *
     * @param summaryId 周汇总 id
     * @return 学生行列表
     */
    List<AssignmentWeekRowEntity> queryBySummary(Long summaryId);

    /**
     * 查询周汇总中某成员的学生行。
     *
     * @param summaryId 周汇总 id
     * @param memberId  班级成员 id
     * @return 学生行实体；不存在返回 null
     */
    AssignmentWeekRowEntity queryBySummaryAndMember(Long summaryId, Long memberId);

    /**
     * 逻辑删除周汇总的全部学生行。
     *
     * @param summaryId 周汇总 id
     * @return 影响行数
     */
    int removeBySummary(Long summaryId);

    /**
     * 逻辑删除周汇总中某成员的学生行（移出成员时使用）。
     *
     * @param summaryId 周汇总 id
     * @param memberId  班级成员 id
     * @return 影响行数
     */
    int removeBySummaryAndMember(Long summaryId, Long memberId);
}
