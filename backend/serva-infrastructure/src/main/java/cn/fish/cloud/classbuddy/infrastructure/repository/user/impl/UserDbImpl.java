package cn.fish.cloud.classbuddy.infrastructure.repository.user.impl;

import cn.fish.cloud.classbuddy.infrastructure.repository.user.UserDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.mapper.UserMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;

/**
 * 用户资源访问实现。
 */
@Repository
public class UserDbImpl implements UserDb {

    private final UserMapper userMapper;

    public UserDbImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public UserEntity queryById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public UserEntity queryByPhone(String phone) {
        return userMapper.selectOne(Wrappers.<UserEntity>lambdaQuery().eq(UserEntity::getPhone, phone));
    }

    @Override
    public UserEntity add(UserEntity entity) {
        userMapper.insert(entity);
        return entity;
    }

    @Override
    public int update(UserEntity entity) {
        return userMapper.updateById(entity);
    }
}
