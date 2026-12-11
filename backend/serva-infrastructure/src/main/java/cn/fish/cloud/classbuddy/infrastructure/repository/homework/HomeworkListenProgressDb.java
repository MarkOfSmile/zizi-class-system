package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkListenProgressEntity;

import java.util.List;

/**
 * 作业听力进度资源访问接口。
 */
public interface HomeworkListenProgressDb {

    /**
     * 查询某篇课文快照的听力进度。
     *
     * @param homeworkId       作业 id
     * @param userId           学生用户 id
     * @param homeworkLessonId 快照 id
     * @return 进度实体；不存在返回 null
     */
    HomeworkListenProgressEntity query(Long homeworkId, Long userId, Long homeworkLessonId);

    /**
     * 查询作业下某学生的全部听力进度。
     *
     * @param homeworkId 作业 id
     * @param userId     学生用户 id
     * @return 进度列表
     */
    List<HomeworkListenProgressEntity> queryByHomeworkAndUser(Long homeworkId, Long userId);

    /**
     * 新增听力进度。
     *
     * @param entity 进度实体
     * @return 写入后的实体
     */
    HomeworkListenProgressEntity add(HomeworkListenProgressEntity entity);

    /**
     * 更新听力进度。
     *
     * @param entity 进度实体
     * @return 影响行数
     */
    int update(HomeworkListenProgressEntity entity);
}
