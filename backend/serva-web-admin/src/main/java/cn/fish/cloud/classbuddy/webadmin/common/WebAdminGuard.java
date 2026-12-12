package cn.fish.cloud.classbuddy.webadmin.common;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.web.auth.AuthContext;
import cn.fish.cloud.classbuddy.web.auth.AuthUser;
import cn.fish.cloud.classbuddy.web.response.StatusEnum;
import cn.fish.cloud.classbuddy.webadmin.auth.WebAdminAuthProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Web 管理端权限守卫。
 *
 * <p>拦截器已校验令牌签名与类型；守卫在 Controller 入口再次确认当前请求携带 web-admin 令牌，
 * 防止后续新增拦截器排除规则时误放行。</p>
 */
@Component
@RequiredArgsConstructor
public class WebAdminGuard {

    private final WebAdminAuthProperties properties;

    /**
     * 要求当前请求为管理端登录。
     */
    public void requireAdmin() {
        AuthUser user = AuthContext.get();
        if (user == null || !properties.getTokenType().equals(user.getType())) {
            throw new BusinessException(StatusEnum.JWT_ERROR.getCode(), "管理端登录已失效，请重新登录");
        }
    }
}
