package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkLessonEntity;

import java.util.List;

/**
 * 作业课文快照资源访问接口。
 */
public interface HomeworkLessonDb {

    /**
     * 查询作业当前课文快照，按作业内顺序升序。
     *
     * @param homeworkId 作业 id
     * @return 快照列表
     */
    List<HomeworkLessonEntity> queryByHomework(Long homeworkId);

    /**
     * 按 id 查询快照。
     *
     * @param id 快照 id
     * @return 快照实体；不存在返回 null
     */
    HomeworkLessonEntity queryById(Long id);

    /**
     * 新增快照。
     *
     * @param entity 快照实体
     * @return 写入后的实体（含主键）
     */
    HomeworkLessonEntity add(HomeworkLessonEntity entity);

    /**
     * 更新快照。
     *
     * @param entity 快照实体
     * @return 影响行数
     */
    int update(HomeworkLessonEntity entity);

    /**
     * 逻辑删除快照。
     *
     * @param id 快照 id
     * @return 影响行数
     */
    int remove(Long id);
}
