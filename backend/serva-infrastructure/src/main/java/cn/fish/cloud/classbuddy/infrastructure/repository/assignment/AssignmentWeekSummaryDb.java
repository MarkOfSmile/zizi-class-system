package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekSummaryEntity;

import java.time.LocalDate;
import java.util.List;

/**
 * 作业周汇总资源访问接口。
 */
public interface AssignmentWeekSummaryDb {

    /**
     * 新增周汇总。
     *
     * @param entity 周汇总实体
     * @return 写入后的实体（含主键）
     */
    AssignmentWeekSummaryEntity add(AssignmentWeekSummaryEntity entity);

    /**
     * 更新周汇总。
     *
     * @param entity 周汇总实体
     * @return 影响行数
     */
    int update(AssignmentWeekSummaryEntity entity);

    /**
     * 按 id 查询周汇总。
     *
     * @param id 周汇总 id
     * @return 周汇总实体；不存在返回 null
     */
    AssignmentWeekSummaryEntity queryById(Long id);

    /**
     * 查询班级的全部周汇总，最近周在前。
     *
     * @param classId 班级 id
     * @return 周汇总列表
     */
    List<AssignmentWeekSummaryEntity> queryByClass(Long classId);

    /**
     * 分页查询班级历史周汇总，最近周在前。
     *
     * @param classId  班级 id
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页条数
     * @return 周汇总分页
     */
    PageData<AssignmentWeekSummaryEntity> queryPageByClass(Long classId, long pageNum, long pageSize);

    /**
     * 查询班级某周的周汇总。
     *
     * @param classId   班级 id
     * @param weekStart 周一日期
     * @return 周汇总实体；不存在返回 null
     */
    AssignmentWeekSummaryEntity queryByClassAndWeek(Long classId, LocalDate weekStart);

    /**
     * 查询某周全部班级的周汇总。
     *
     * @param weekStart 周一日期
     * @return 周汇总列表
     */
    List<AssignmentWeekSummaryEntity> queryAllInWeek(LocalDate weekStart);

    /**
     * 逻辑删除班级的全部周汇总。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);
}
