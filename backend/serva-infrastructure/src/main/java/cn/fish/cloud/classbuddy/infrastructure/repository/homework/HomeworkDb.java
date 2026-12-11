package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 作业资源访问接口：数据库访问的唯一出口。
 */
public interface HomeworkDb {

    /**
     * 按 id 查询未删除作业。
     *
     * @param id 作业 id
     * @return 作业实体；不存在返回 null
     */
    HomeworkEntity queryById(Long id);

    /**
     * 按 id 集合查询未删除作业。
     *
     * @param ids 作业 id 集合
     * @return 作业列表
     */
    List<HomeworkEntity> queryByIds(List<Long> ids);

    /**
     * 查询老师某时间段发布的作业。
     *
     * @param teacherId 老师用户 id
     * @param start     起始时间（含）
     * @param end       结束时间（不含）
     * @return 作业列表
     */
    List<HomeworkEntity> queryByTeacherPublishedBetween(Long teacherId, LocalDateTime start, LocalDateTime end);

    /**
     * 查询学生可见的班级作业分页。
     *
     * @param classId  班级 id
     * @param joinedAt 成员加入时间
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 作业列表
     */
    List<HomeworkEntity> queryVisiblePage(Long classId, LocalDateTime joinedAt, long pageNum, long pageSize);

    /**
     * 统计学生可见的班级作业数。
     *
     * @param classId  班级 id
     * @param joinedAt 成员加入时间
     * @return 作业数
     */
    long countVisible(Long classId, LocalDateTime joinedAt);

    /**
     * 新增作业。
     *
     * @param entity 作业实体
     * @return 写入后的实体（含主键）
     */
    HomeworkEntity add(HomeworkEntity entity);

    /**
     * 更新作业。
     *
     * @param entity 作业实体
     * @return 影响行数
     */
    int update(HomeworkEntity entity);
}
