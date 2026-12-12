package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingEntity;

import java.util.List;

/**
 * 作业书写任务资源访问接口。
 */
public interface HomeworkWritingDb {

    /**
     * 查询学生某次作业的书写任务。
     *
     * @param homeworkId 作业 id
     * @param userId     学生用户 id
     * @return 书写任务实体；不存在返回 null
     */
    HomeworkWritingEntity query(Long homeworkId, Long userId);

    /**
     * 按 id 查询书写任务。
     *
     * @param id 书写任务 id
     * @return 书写任务实体；不存在返回 null
     */
    HomeworkWritingEntity queryById(Long id);

    /**
     * 查询指定作业下待批改的书写任务，按提交时间倒序。
     *
     * @param homeworkIds 作业 id 集合
     * @return 待批改书写任务列表
     */
    List<HomeworkWritingEntity> queryPendingByHomeworkIds(List<Long> homeworkIds);

    /**
     * 新增书写任务。
     *
     * @param entity 书写任务实体
     * @return 写入后的实体
     */
    HomeworkWritingEntity add(HomeworkWritingEntity entity);

    /**
     * 更新书写任务。
     *
     * @param entity 书写任务实体
     * @return 影响行数
     */
    int update(HomeworkWritingEntity entity);

    /**
     * 清空批改信息；{@link #update} 不更新 null 字段，因此单独提供显式置空。
     *
     * @param id 书写任务 id
     * @return 影响行数
     */
    int clearGrade(Long id);
}
