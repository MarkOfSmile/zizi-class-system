package cn.fish.cloud.classbuddy.infrastructure.repository.user.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.UserDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.mapper.UserMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Repository;

import java.util.List;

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
    public UserEntity queryByPhoneIncludingDeleted(String phone) {
        return phone == null ? null : userMapper.selectByPhoneIncludingDeleted(phone);
    }

    @Override
    public List<UserEntity> queryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return userMapper.selectBatchIds(ids);
    }

    @Override
    public PageData<UserAdminRow> queryAdminPage(String keyword, long pageNum, long pageSize) {
        IPage<UserAdminRow> result = userMapper.selectAdminPage(new Page<>(pageNum, pageSize), keyword);
        return PageData.of(result.getRecords(), result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Override
    public UserAdminRow queryAdminById(Long id) {
        return id == null ? null : userMapper.selectAdminById(id);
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

    @Override
    public int remove(Long id) {
        return id == null ? 0 : userMapper.deleteById(id);
    }
}
