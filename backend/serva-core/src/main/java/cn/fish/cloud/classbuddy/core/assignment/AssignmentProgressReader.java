package cn.fish.cloud.classbuddy.core.assignment;

import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentClassStatsDTO;

/**
 * 班级作业进度读取器：为班级列表/详情提供学生待完成与班级统计。
 *
 * <p>只读新作业模型；学生可见性按「目标班级包含该班且发布时间不早于加入时间」计算。</p>
 */
public interface AssignmentProgressReader {

    /**
     * 判断学生在某班是否仍有待完成作业。
     *
     * @param userId  学生用户 id
     * @param classId 班级 id
     * @return 存在待完成作业返回 true；非本班已加入成员返回 false
     */
    boolean hasPending(Long userId, Long classId);

    /**
     * 统计学生在某班的待完成作业数。
     *
     * @param userId  学生用户 id
     * @param classId 班级 id
     * @return 待完成作业数；非本班已加入成员返回 0
     */
    long countPending(Long userId, Long classId);

    /**
     * 统计班级作业概况：目标作业数、待完成学生数与最近发布时间。
     *
     * @param classId 班级 id
     * @return 班级作业统计；无作业或班级为空时数值为 0、时间为 null
     */
    AssignmentClassStatsDTO classStats(Long classId);
}
