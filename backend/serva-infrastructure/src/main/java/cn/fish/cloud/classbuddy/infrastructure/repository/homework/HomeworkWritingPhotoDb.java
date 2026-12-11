package cn.fish.cloud.classbuddy.infrastructure.repository.homework;

import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkWritingPhotoEntity;

import java.util.List;

/**
 * 作业书写照片资源访问接口。
 */
public interface HomeworkWritingPhotoDb {

    /**
     * 查询书写任务的照片，按顺序升序。
     *
     * @param writingId 书写任务 id
     * @return 照片列表
     */
    List<HomeworkWritingPhotoEntity> queryByWriting(Long writingId);

    /**
     * 按 id 查询照片。
     *
     * @param id 照片 id
     * @return 照片实体；不存在返回 null
     */
    HomeworkWritingPhotoEntity queryById(Long id);

    /**
     * 新增照片。
     *
     * @param entity 照片实体
     * @return 写入后的实体
     */
    HomeworkWritingPhotoEntity add(HomeworkWritingPhotoEntity entity);

    /**
     * 逻辑删除照片。
     *
     * @param id 照片 id
     * @return 影响行数
     */
    int remove(Long id);
}
