package cn.fish.cloud.classbuddy.infrastructure.repository.summary;

import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryRowEntity;

import java.util.List;

/**
 * 周汇总学生行资源访问接口。
 */
public interface WeeklySummaryRowDb {

    /**
     * 查询汇总全部学生行，按排序升序。
     *
     * @param summaryId 汇总 id
     * @return 学生行列表
     */
    List<WeeklySummaryRowEntity> queryBySummary(Long summaryId);

    /**
     * 查询汇总中指定成员行。
     *
     * @param summaryId 汇总 id
     * @param memberId  成员 id
     * @return 学生行；不存在返回 null
     */
    WeeklySummaryRowEntity queryBySummaryAndMember(Long summaryId, Long memberId);

    /**
     * 新增学生行。
     *
     * @param entity 学生行
     * @return 写入后的实体
     */
    WeeklySummaryRowEntity add(WeeklySummaryRowEntity entity);

    /**
     * 更新学生行。
     *
     * @param entity 学生行
     * @return 影响行数
     */
    int update(WeeklySummaryRowEntity entity);

    /**
     * 逻辑删除汇总全部学生行。
     *
     * @param summaryId 汇总 id
     * @return 影响行数
     */
    int removeBySummary(Long summaryId);

    /**
     * 逻辑删除汇总中指定成员行。
     *
     * @param summaryId 汇总 id
     * @param memberId  成员 id
     * @return 影响行数
     */
    int removeBySummaryAndMember(Long summaryId, Long memberId);
}
