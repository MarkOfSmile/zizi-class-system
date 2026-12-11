package cn.fish.cloud.classbuddy.infrastructure.repository.summary;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryEntity;

import java.time.LocalDate;
import java.util.List;

/**
 * 周汇总资源访问接口。
 */
public interface WeeklySummaryDb {

    /**
     * 查询班级某自然周汇总。
     *
     * @param classId   班级 id
     * @param weekStart 周一日期
     * @return 汇总实体；不存在返回 null
     */
    WeeklySummaryEntity queryByClassAndWeek(Long classId, LocalDate weekStart);

    /**
     * 按 id 查询汇总。
     *
     * @param id 汇总 id
     * @return 汇总实体；不存在返回 null
     */
    WeeklySummaryEntity queryById(Long id);

    /**
     * 分页查询班级历史汇总。
     *
     * @param classId  班级 id
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 汇总分页
     */
    PageData<WeeklySummaryEntity> queryPageByClass(Long classId, long pageNum, long pageSize);

    /**
     * 查询班级全部汇总（周倒序）。
     *
     * @param classId 班级 id
     * @return 汇总列表
     */
    List<WeeklySummaryEntity> queryByClass(Long classId);

    /**
     * 查询班级最近一份汇总。
     *
     * @param classId 班级 id
     * @return 汇总实体；不存在返回 null
     */
    WeeklySummaryEntity queryLatestByClass(Long classId);

    /**
     * 新增汇总。
     *
     * @param entity 汇总实体
     * @return 写入后的实体
     */
    WeeklySummaryEntity add(WeeklySummaryEntity entity);

    /**
     * 更新汇总。
     *
     * @param entity 汇总实体
     * @return 影响行数
     */
    int update(WeeklySummaryEntity entity);

    /**
     * 逻辑删除班级全部汇总。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);
}
