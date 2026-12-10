package cn.fish.cloud.classbuddy.infrastructure.repository.reading;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordAggregateRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordEntity;

import java.util.List;

/**
 * 朗读练习记录资源访问接口：数据库访问的唯一出口。
 */
public interface ReadingRecordDb {

    /**
     * 新增朗读记录。
     *
     * @param entity 记录实体
     * @return 写入后的实体（含主键）
     */
    ReadingRecordEntity add(ReadingRecordEntity entity);

    /**
     * 按 id 查询朗读记录。
     *
     * @param id 记录 id
     * @return 记录实体；不存在或已删除返回 null
     */
    ReadingRecordEntity queryById(Long id);

    /**
     * 分页查询当前用户在指定课文下的练习记录。
     *
     * @param userId   用户 id
     * @param lessonId 课文 id
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页记录数
     * @return 分页结果，按练习时间倒序
     */
    PageData<ReadingRecordEntity> queryPage(Long userId, Long lessonId, long pageNum, long pageSize);

    /**
     * 按课文聚合当前用户的练习记录。
     *
     * @param userId 用户 id
     * @return 聚合行，按最近练习时间倒序
     */
    List<ReadingRecordAggregateRow> aggregateByUser(Long userId);
}
