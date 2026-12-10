package cn.fish.cloud.classbuddy.webapp.common;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.UserErrorCode;
import cn.fish.cloud.classbuddy.core.user.UserCoreService;
import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 管理员权限守卫。
 *
 * <p>管理员身份不写入 JWT，由管理接口在每次请求时显式调用 {@link #requireAdmin()} 查库校验，
 * 避免令牌有效期内的撤权不生效。用户不存在与非管理员统一返回 11003，不暴露账号存在性。</p>
 */
@Component
@RequiredArgsConstructor
public class AdminGuard {

    private final UserCoreService userCoreService;

    /**
     * 校验当前登录用户为管理员。
     *
     * <p>非管理员、用户不存在或已删除均抛出 11003「无管理员权限」。</p>
     */
    public void requireAdmin() {
        Long userId = CurrentUser.id();
        UserDTO user;
        try {
            user = userCoreService.queryById(userId);
        }
        catch (BusinessException e) {
            throw UserErrorCode.ADMIN_REQUIRED.toException();
        }
        if (!user.isAdmin()) {
            throw UserErrorCode.ADMIN_REQUIRED.toException();
        }
    }
}