package cn.fish.cloud.classbuddy.core.user.impl;

import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.user.UserCoreService;
import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;
import cn.fish.cloud.classbuddy.core.user.support.UserConverter;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.UserDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 用户核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class UserCoreServiceImpl implements UserCoreService {

    private final UserDb userDb;

    @Override
    public UserDTO queryById(Long id) {
        if (id == null) {
            throw ExampleErrorCode.USER_NOT_FOUND.toException();
        }
        UserEntity entity = userDb.queryById(id);
        if (entity == null) {
            throw ExampleErrorCode.USER_NOT_FOUND.toException();
        }
        return UserConverter.toDto(entity);
    }
}
