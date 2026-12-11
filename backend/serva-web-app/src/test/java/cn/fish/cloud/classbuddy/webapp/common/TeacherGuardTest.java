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
 * 老师权限守卫单元测试：老师放行、非老师/管理员/用户不存在统一 11004。
 */
@ExtendWith(MockitoExtension.class)
class TeacherGuardTest {

    private static final long USER_ID = 100L;

    @Mock
    private UserCoreService userCoreService;

    @InjectMocks
    private TeacherGuard teacherGuard;

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void shouldAllowTeacher() {
        AuthContext.set(new AuthUser(String.valueOf(USER_ID), "app"));
        when(userCoreService.queryById(USER_ID)).thenReturn(user(true, false));

        assertDoesNotThrow(() -> teacherGuard.requireTeacher());
    }

    @Test
    void shouldRejectNonTeacher() {
        AuthContext.set(new AuthUser(String.valueOf(USER_ID), "app"));
        when(userCoreService.queryById(USER_ID)).thenReturn(user(false, false));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> teacherGuard.requireTeacher());

        assertEquals("11004", exception.getCode());
    }

    @Test
    void shouldRejectAdminWhoIsNotTeacher() {
        AuthContext.set(new AuthUser(String.valueOf(USER_ID), "app"));
        when(userCoreService.queryById(USER_ID)).thenReturn(user(false, true));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> teacherGuard.requireTeacher());

        assertEquals("11004", exception.getCode());
    }

    @Test
    void shouldRejectMissingUserWithTeacherRequiredCode() {
        AuthContext.set(new AuthUser(String.valueOf(USER_ID), "app"));
        when(userCoreService.queryById(USER_ID)).thenThrow(ExampleErrorCode.USER_NOT_FOUND.toException());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> teacherGuard.requireTeacher());

        assertEquals("11004", exception.getCode());
    }

    @Test
    void shouldRejectUnauthenticatedRequest() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> teacherGuard.requireTeacher());

        assertEquals("303", exception.getCode());
    }

    private static UserDTO user(boolean teacher, boolean admin) {
        UserDTO dto = new UserDTO();
        dto.setId(USER_ID);
        dto.setTeacher(teacher);
        dto.setAdmin(admin);
        return dto;
    }
}
