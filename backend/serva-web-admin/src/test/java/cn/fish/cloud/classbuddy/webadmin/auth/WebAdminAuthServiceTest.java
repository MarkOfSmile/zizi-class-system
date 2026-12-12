package cn.fish.cloud.classbuddy.webadmin.auth;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 管理端固定账号认证服务单元测试。
 */
class WebAdminAuthServiceTest {

    private WebAdminAuthProperties properties;

    private WebAdminAuthService authService;

    @BeforeEach
    void setUp() {
        properties = new WebAdminAuthProperties();
        properties.setUsername("admin");
        properties.setPassword("test-password");
        properties.setTokenExpirySeconds(43200);
        properties.setTokenType("web-admin");
        authService = new WebAdminAuthService(properties);
    }

    @Test
    void shouldIssueWebAdminToken() {
        WebAdminLoginDTO login = authService.login("admin", "test-password");

        assertNotNull(login.token());
        assertEquals(43200, login.expiresIn());
        assertEquals("admin", login.username());
    }

    @Test
    void shouldRejectWrongPassword() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.login("admin", "wrong"));

        assertEquals("11005", exception.getCode());
    }

    @Test
    void shouldRejectWrongUsername() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.login("other", "test-password"));

        assertEquals("11005", exception.getCode());
    }

    @Test
    void shouldRejectBlankCredentials() {
        assertEquals("11005", assertThrows(BusinessException.class,
                () -> authService.login(null, null)).getCode());
        assertEquals("11005", assertThrows(BusinessException.class,
                () -> authService.login("", "")).getCode());
    }

    @Test
    void shouldRejectWhenConfiguredPasswordBlank() {
        properties.setPassword("");

        assertEquals("11005", assertThrows(BusinessException.class,
                () -> authService.login("admin", "")).getCode());
    }
}
