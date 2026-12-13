package cn.fish.cloud.classbuddy.infrastructure.repository.assignment;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentOtherFileEntity;

import java.util.List;

/**
 * 作业其它任务附件资源访问接口。
 */
public interface AssignmentOtherFileDb {

    /**
     * 新增附件。
     *
     * @param entity 附件实体
     * @return 写入后的实体（含主键）
     */
    AssignmentOtherFileEntity add(AssignmentOtherFileEntity entity);

    /**
     * 按 id 查询附件。
     *
     * @param id 附件 id
     * @return 附件实体；不存在返回 null
     */
    AssignmentOtherFileEntity queryById(Long id);

    /**
     * 查询某次其它作业提交的附件，按顺序升序。
     *
     * @param otherId 其它作业提交 id
     * @return 附件列表
     */
    List<AssignmentOtherFileEntity> queryByOther(Long otherId);

    /**
     * 统计某次其它作业提交的附件数。
     *
     * @param otherId 其它作业提交 id
     * @return 附件数
     */
    long countByOther(Long otherId);

    /**
     * 逻辑删除某次其它作业提交的全部附件。
     *
     * @param otherId 其它作业提交 id
     * @return 影响行数
     */
    int removeByOther(Long otherId);

    /**
     * 按 id 逻辑删除附件。
     *
     * @param id 附件 id
     * @return 影响行数
     */
    int removeById(Long id);
}
