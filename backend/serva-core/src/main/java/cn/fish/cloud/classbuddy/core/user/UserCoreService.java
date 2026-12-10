package cn.fish.cloud.classbuddy.core.user;

import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;

/**
 * 用户核心服务：跨端复用的用户查询能力。
 */
public interface UserCoreService {

    /**
     * 按 id 查询用户。
     *
     * @param id 用户 id
     * @return 用户业务对象
     */
    UserDTO queryById(Long id);
}
