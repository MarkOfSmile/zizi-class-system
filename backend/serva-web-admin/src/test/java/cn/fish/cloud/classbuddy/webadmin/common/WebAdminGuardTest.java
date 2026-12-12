package cn.fish.cloud.classbuddy.webadmin.common;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.web.auth.AuthContext;
import cn.fish.cloud.classbuddy.web.auth.AuthUser;
import cn.fish.cloud.classbuddy.webadmin.auth.WebAdminAuthProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 管理端权限守卫单元测试：只放行 web-admin 令牌。
 */
class WebAdminGuardTest {

    private final WebAdminGuard guard = new WebAdminGuard(new WebAdminAuthProperties());

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void shouldAllowWebAdminToken() {
        AuthContext.set(new AuthUser("admin", "web-admin"));

        assertDoesNotThrow(guard::requireAdmin);
    }

    @Test
    void shouldRejectAppToken() {
        AuthContext.set(new AuthUser("100", "app"));

        BusinessException exception = assertThrows(BusinessException.class, guard::requireAdmin);

        assertEquals("303", exception.getCode());
    }

    @Test
    void shouldRejectMissingToken() {
        BusinessException exception = assertThrows(BusinessException.class, guard::requireAdmin);

        assertEquals("303", exception.getCode());
    }
}
