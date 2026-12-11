package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkSentenceResultEntity;

import java.util.List;

/**
 * 作业逐句评测结果资源访问接口。
 */
public interface HomeworkSentenceResultDb {

    /**
     * 查询单句结果。
     *
     * @param homeworkId       作业 id
     * @param userId           学生用户 id
     * @param taskType         任务类型
     * @param homeworkLessonId 快照 id
     * @param seq              句序
     * @return 结果实体；不存在返回 null
     */
    HomeworkSentenceResultEntity query(Long homeworkId, Long userId, Integer taskType, Long homeworkLessonId,
                                       Integer seq);

    /**
     * 查询作业下某学生某项任务的全部句子结果。
     *
     * @param homeworkId 作业 id
     * @param userId     学生用户 id
     * @param taskType   任务类型
     * @return 结果列表
     */
    List<HomeworkSentenceResultEntity> queryByHomeworkUserTask(Long homeworkId, Long userId, Integer taskType);

    /**
     * 查询作业下某学生的全部句子结果（读/背）。
     *
     * @param homeworkId 作业 id
     * @param userId     学生用户 id
     * @return 结果列表
     */
    List<HomeworkSentenceResultEntity> queryByHomeworkUser(Long homeworkId, Long userId);

    /**
     * 新增结果。
     *
     * @param entity 结果实体
     * @return 写入后的实体
     */
    HomeworkSentenceResultEntity add(HomeworkSentenceResultEntity entity);

    /**
     * 更新结果。
     *
     * @param entity 结果实体
     * @return 影响行数
     */
    int update(HomeworkSentenceResultEntity entity);
}
