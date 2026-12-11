package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkTaskStatusEntity;

import java.util.List;

/**
 * 作业听/读/背任务状态资源访问接口。
 */
public interface HomeworkTaskStatusDb {

    /**
     * 查询任务状态。
     *
     * @param homeworkId 作业 id
     * @param userId     学生用户 id
     * @param taskType   任务类型
     * @return 状态实体；不存在返回 null
     */
    HomeworkTaskStatusEntity query(Long homeworkId, Long userId, Integer taskType);

    /**
     * 查询作业下某学生的全部任务状态。
     *
     * @param homeworkId 作业 id
     * @param userId     学生用户 id
     * @return 状态列表
     */
    List<HomeworkTaskStatusEntity> queryByHomeworkAndUser(Long homeworkId, Long userId);

    /**
     * 新增任务状态。
     *
     * @param entity 状态实体
     * @return 写入后的实体
     */
    HomeworkTaskStatusEntity add(HomeworkTaskStatusEntity entity);

    /**
     * 更新任务状态。
     *
     * @param entity 状态实体
     * @return 影响行数
     */
    int update(HomeworkTaskStatusEntity entity);
}
