package cn.fish.cloud.classbuddy.infrastructure.repository.user;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;

import java.util.List;

/**
 * 用户资源访问接口：数据库访问的唯一出口。
 */
public interface UserDb {

    /**
     * 按 id 查询未删除用户。
     *
     * @param id 用户 id
     * @return 用户实体；不存在返回 null
     */
    UserEntity queryById(Long id);

    /**
     * 按手机号查询未删除用户。
     *
     * @param phone 手机号
     * @return 用户实体；不存在返回 null
     */
    UserEntity queryByPhone(String phone);

    /**
     * 按手机号查询用户，包含已逻辑删除记录。
     *
     * @param phone 手机号
     * @return 用户实体；不存在返回 null
     */
    UserEntity queryByPhoneIncludingDeleted(String phone);

    /**
     * 按 id 集合批量查询未删除用户。
     *
     * @param ids 用户 id 集合
     * @return 用户列表
     */
    List<UserEntity> queryByIds(List<Long> ids);

    /**
     * 管理端用户分页查询。
     *
     * @param keyword  手机号/昵称模糊关键字，可为空
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页记录数
     * @return 分页投影
     */
    PageData<UserAdminRow> queryAdminPage(String keyword, long pageNum, long pageSize);

    /**
     * 按 id 查询管理端用户投影。
     *
     * @param id 用户 id
     * @return 分页投影；不存在或已删除返回 null
     */
    UserAdminRow queryAdminById(Long id);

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

    /**
     * 逻辑删除用户。
     *
     * @param id 用户 id
     * @return 影响行数
     */
    int remove(Long id);
}
