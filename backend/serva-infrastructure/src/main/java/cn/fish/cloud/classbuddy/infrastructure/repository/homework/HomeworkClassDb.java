package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkClassEntity;

import java.util.List;

/**
 * 作业目标班级资源访问接口。
 */
public interface HomeworkClassDb {

    /**
     * 查询作业的目标班级。
     *
     * @param homeworkId 作业 id
     * @return 目标班级关系列表
     */
    List<HomeworkClassEntity> queryByHomework(Long homeworkId);

    /**
     * 查询班级的全部作业关系。
     *
     * @param classId 班级 id
     * @return 关系列表
     */
    List<HomeworkClassEntity> queryByClass(Long classId);

    /**
     * 查询作业与班级的目标关系。
     *
     * @param homeworkId 作业 id
     * @param classId    班级 id
     * @return 关系实体；不存在返回 null
     */
    HomeworkClassEntity queryByHomeworkAndClass(Long homeworkId, Long classId);

    /**
     * 新增目标关系。
     *
     * @param entity 关系实体
     * @return 写入后的实体
     */
    HomeworkClassEntity add(HomeworkClassEntity entity);

    /**
     * 逻辑删除作业的全部目标关系。
     *
     * @param homeworkId 作业 id
     * @return 影响行数
     */
    int removeByHomework(Long homeworkId);

    /**
     * 逻辑删除班级的全部目标关系。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);
}
