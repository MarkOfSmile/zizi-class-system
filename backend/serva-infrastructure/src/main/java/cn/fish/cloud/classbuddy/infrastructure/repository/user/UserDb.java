package cn.fish.cloud.classbuddy.infrastructure.repository.user;

import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;

/**
 * 用户资源访问接口：数据库访问的唯一出口。
 */
public interface UserDb {

    /**
     * 按 id 查询用户。
     *
     * @param id 用户 id
     * @return 用户实体；不存在返回 null
     */
    UserEntity queryById(Long id);

    /**
     * 按手机号查询用户。
     *
     * @param phone 手机号
     * @return 用户实体；不存在返回 null
     */
    UserEntity queryByPhone(String phone);

    /**
     * 新增用户。
     *
     * @param entity 用户实体
     * @return 写入后的实体（含主键）
     */
    UserEntity add(UserEntity entity);

    /**
     * 更新用户。
     *
     * @param entity 用户实体
     * @return 影响行数
     */
    int update(UserEntity entity);
}
