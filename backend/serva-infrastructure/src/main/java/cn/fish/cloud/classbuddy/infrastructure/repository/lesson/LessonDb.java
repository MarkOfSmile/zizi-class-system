package cn.fish.cloud.classbuddy.infrastructure.repository.lesson;

import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;

import java.util.List;

/**
 * 朗读课文资源访问接口：数据库访问的唯一出口。
 */
public interface LessonDb {

    /**
     * 查询课本下全部未删除课文，按单元排序、录入顺序排列。
     *
     * @param textbookId 课本 id
     * @return 课文列表
     */
    List<LessonEntity> queryByTextbook(Long textbookId);

    /**
     * 查询全部未删除课文。
     *
     * @return 课文列表
     */
    List<LessonEntity> queryAllActive();

    /**
     * 按 id 查询课文。
     *
     * @param id 课文 id
     * @return 课文实体；不存在或已删除返回 null
     */
    LessonEntity queryById(Long id);

    /**
     * 新增课文。
     *
     * @param entity 课文实体
     * @return 写入后的实体（含主键）
     */
    LessonEntity add(LessonEntity entity);

    /**
     * 更新课文。
     *
     * @param entity 课文实体
     * @return 影响行数
     */
    int update(LessonEntity entity);

    /**
     * 逻辑删除课文。
     *
     * @param id 课文 id
     * @return 影响行数
     */
    int remove(Long id);

    /**
     * 逻辑删除课本下全部课文。
     *
     * @param textbookId 课本 id
     * @return 影响行数
     */
    int removeByTextbook(Long textbookId);

    /**
     * 查询课本下最大单元排序。
     *
     * @param textbookId 课本 id
     * @return 最大单元排序；无课文返回 null
     */
    Integer queryMaxUnitSort(Long textbookId);

    /**
     * 查询课本下同名单元的第一篇课文。
     *
     * @param textbookId 课本 id
     * @param unitName   单元名称
     * @return 课文实体；不存在返回 null
     */
    LessonEntity queryFirstByUnit(Long textbookId, String unitName);
}
