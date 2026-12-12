package cn.fish.cloud.classbuddy.core.auth.impl;

import cn.fish.cloud.classbuddy.common.jwt.JWTUtils;
import cn.fish.cloud.classbuddy.core.auth.AuthCoreService;
import cn.fish.cloud.classbuddy.core.auth.config.AuthProperties;
import cn.fish.cloud.classbuddy.core.auth.entity.LoginDTO;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.errorcode.UserErrorCode;
import cn.fish.cloud.classbuddy.core.user.support.UserConverter;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.UserDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * 认证核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class AuthCoreServiceImpl implements AuthCoreService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final UserDb userDb;

    private final AuthProperties authProperties;

    @Override
    public LoginDTO phoneLogin(String phone, String password) {
        String normalized = phone == null ? "" : phone.trim();
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            throw ExampleErrorCode.PHONE_INVALID.toException();
        }
        String normalizedPassword = password == null ? "" : password.trim();
        if (!authProperties.getDefaultPassword().equals(normalizedPassword)) {
            throw UserErrorCode.LOGIN_FAILED.toException();
        }
        UserEntity user = userDb.queryByPhone(normalized);
        if (user == null) {
            // 已删除手机号不再自动注册，返回停用提示
            if (userDb.queryByPhoneIncludingDeleted(normalized) != null) {
                throw UserErrorCode.ACCOUNT_DISABLED.toException();
            }
            user = register(normalized);
        }
        String token = JWTUtils.createToken(String.valueOf(user.getId()), authProperties.getTokenType(),
                authProperties.getTokenExpirySeconds());
        LoginDTO login = new LoginDTO();
        login.setToken(token);
        login.setExpiresIn(authProperties.getTokenExpirySeconds());
        login.setUser(UserConverter.toDto(user));
        return login;
    }

    /**
     * 自动注册手机号用户；并发首登触发唯一索引冲突时回查已写入记录。
     */
    private UserEntity register(String phone) {
        UserEntity user = new UserEntity();
        user.setPhone(phone);
        user.setNickname("用户" + phone.substring(phone.length() - 4));
        try {
            return userDb.add(user);
        }
        catch (DuplicateKeyException e) {
            UserEntity existing = userDb.queryByPhone(phone);
            if (existing == null) {
                throw e;
            }
            return existing;
        }
    }
}
