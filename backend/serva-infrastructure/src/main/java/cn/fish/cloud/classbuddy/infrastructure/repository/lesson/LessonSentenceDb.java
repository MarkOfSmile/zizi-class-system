package cn.fish.cloud.classbuddy.infrastructure.repository.lesson;

import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;

import java.util.List;

/**
 * 朗读课文句子资源访问接口：数据库访问的唯一出口。
 */
public interface LessonSentenceDb {

    /**
     * 查询课文下全部未删除句子，按句序升序排列。
     *
     * @param lessonId 课文 id
     * @return 句子列表
     */
    List<LessonSentenceEntity> queryByLesson(Long lessonId);

    /**
     * 查询全部未删除句子，按 id 升序排列；供资源版本指纹计算使用。
     *
     * @return 句子列表
     */
    List<LessonSentenceEntity> queryAllActive();

    /**
     * 按 id 查询句子。
     *
     * @param id 句子 id
     * @return 句子实体；不存在或已删除返回 null
     */
    LessonSentenceEntity queryById(Long id);

    /**
     * 新增句子。
     *
     * @param entity 句子实体
     * @return 写入后的实体（含主键）
     */
    LessonSentenceEntity add(LessonSentenceEntity entity);

    /**
     * 更新句子。
     *
     * @param entity 句子实体
     * @return 影响行数
     */
    int update(LessonSentenceEntity entity);

    /**
     * 逻辑删除句子。
     *
     * @param id 句子 id
     * @return 影响行数
     */
    int remove(Long id);

    /**
     * 逻辑删除课文下全部句子。
     *
     * @param lessonId 课文 id
     * @return 影响行数
     */
    int removeByLesson(Long lessonId);

    /**
     * 更新句子时间轴；空值会写入 NULL。
     *
     * @param id      句子 id
     * @param startMs 起始毫秒，可为空
     * @param endMs   结束毫秒，可为空
     * @return 影响行数
     */
    int updateTiming(Long id, Integer startMs, Integer endMs);
}
