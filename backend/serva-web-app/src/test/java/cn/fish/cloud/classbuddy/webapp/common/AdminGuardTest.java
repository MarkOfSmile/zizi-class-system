package cn.fish.cloud.classbuddy.webapp.common;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.user.UserCoreService;
import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;
import cn.fish.cloud.classbuddy.web.auth.AuthContext;
import cn.fish.cloud.classbuddy.web.auth.AuthUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 管理员权限守卫单元测试：管理员放行、非管理员与用户不存在统一 11003。
 */
@ExtendWith(MockitoExtension.class)
class AdminGuardTest {

    private static final long USER_ID = 100L;

    @Mock
    private UserCoreService userCoreService;

    @InjectMocks
    private AdminGuard adminGuard;

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void shouldAllowAdminUser() {
        AuthContext.set(new AuthUser(String.valueOf(USER_ID), "app"));
        when(userCoreService.queryById(USER_ID)).thenReturn(user(true));

        assertDoesNotThrow(() -> adminGuard.requireAdmin());
    }

    @Test
    void shouldRejectNonAdminUser() {
        AuthContext.set(new AuthUser(String.valueOf(USER_ID), "app"));
        when(userCoreService.queryById(USER_ID)).thenReturn(user(false));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminGuard.requireAdmin());

        assertEquals("11003", exception.getCode());
    }

    @Test
    void shouldRejectMissingUserWithAdminRequiredCode() {
        AuthContext.set(new AuthUser(String.valueOf(USER_ID), "app"));
        when(userCoreService.queryById(USER_ID)).thenThrow(ExampleErrorCode.USER_NOT_FOUND.toException());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminGuard.requireAdmin());

        assertEquals("11003", exception.getCode());
    }

    @Test
    void shouldRejectUnauthenticatedRequest() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminGuard.requireAdmin());

        assertEquals("303", exception.getCode());
    }

    private static UserDTO user(boolean admin) {
        UserDTO dto = new UserDTO();
        dto.setId(USER_ID);
        dto.setAdmin(admin);
        return dto;
    }
}