package cn.fish.cloud.classbuddy.core.summary;

import java.time.LocalDate;

/**
 * 周汇总生成核心服务。
 */
public interface WeeklySummaryGenerateCoreService {

    /**
     * 生成/更新指定自然周的班级汇总。
     *
     * @param weekStart 周一日期
     * @param finalize  是否定稿
     * @param classId   班级 id；为空时处理全部班级
     * @return 生成或更新的汇总数
     */
    int generateWeek(LocalDate weekStart, boolean finalize, Long classId);

    /**
     * 定时任务入口：按业务日期决定定稿或更新上一自然周。
     *
     * @param today 业务日期（Asia/Shanghai）
     * @return 生成或更新的汇总数
     */
    int runScheduled(LocalDate today);

    /**
     * 测试专用触发：按指定周生成/定稿。
     *
     * @param weekStart 周一日期；为空时取上一自然周
     * @param finalize  是否定稿
     * @param classId   班级 id；为空时处理全部班级
     * @return 生成或更新的汇总数
     */
    int trigger(LocalDate weekStart, Boolean finalize, Long classId);
}
