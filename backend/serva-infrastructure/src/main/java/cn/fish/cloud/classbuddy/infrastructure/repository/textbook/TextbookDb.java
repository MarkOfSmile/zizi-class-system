package cn.fish.cloud.classbuddy.infrastructure.repository.textbook;

import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;

import java.util.List;

/**
 * 朗读课本资源访问接口：数据库访问的唯一出口。
 */
public interface TextbookDb {

    /**
     * 查询全部未删除课本，按年级升序、册次升序排列。
     *
     * @return 课本列表
     */
    List<TextbookEntity> queryAll();

    /**
     * 按 id 查询课本。
     *
     * @param id 课本 id
     * @return 课本实体；不存在或已删除返回 null
     */
    TextbookEntity queryById(Long id);

    /**
     * 按 id 集合查询未删除课本。
     *
     * @param ids 课本 id 集合
     * @return 课本列表
     */
    List<TextbookEntity> queryByIds(List<Long> ids);

    /**
     * 按年级与册次查询未删除课本。
     *
     * @param grade    年级
     * @param semester 册次
     * @return 课本实体；不存在返回 null
     */
    TextbookEntity queryByGradeSemester(Integer grade, Integer semester);

    /**
     * 新增课本。
     *
     * @param entity 课本实体
     * @return 写入后的实体（含主键）
     */
    TextbookEntity add(TextbookEntity entity);

    /**
     * 更新课本。
     *
     * @param entity 课本实体
     * @return 影响行数
     */
    int update(TextbookEntity entity);

    /**
     * 逻辑删除课本。
     *
     * @param id 课本 id
     * @return 影响行数
     */
    int remove(Long id);
}
