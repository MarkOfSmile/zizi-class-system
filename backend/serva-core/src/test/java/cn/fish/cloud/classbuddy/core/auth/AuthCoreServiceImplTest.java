package cn.fish.cloud.classbuddy.core.auth;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.auth.config.AuthProperties;
import cn.fish.cloud.classbuddy.core.auth.entity.LoginDTO;
import cn.fish.cloud.classbuddy.core.auth.impl.AuthCoreServiceImpl;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.UserDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 手机号登录核心服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class AuthCoreServiceImplTest {

    private static final String PHONE = "13800138000";

    @Mock
    private UserDb userDb;

    private final AuthProperties authProperties = new AuthProperties();

    private AuthCoreServiceImpl authCoreService;

    @BeforeEach
    void setUp() {
        authCoreService = new AuthCoreServiceImpl(userDb, authProperties);
    }

    @Test
    void shouldLoginExistingUserWithoutRegister() {
        UserEntity user = new UserEntity();
        user.setId(100L);
        user.setPhone(PHONE);
        user.setNickname("老用户");
        when(userDb.queryByPhone(PHONE)).thenReturn(user);

        LoginDTO login = authCoreService.phoneLogin(PHONE, authProperties.getDefaultPassword());

        assertNotNull(login.getToken());
        assertEquals(100L, login.getUser().getId());
        assertEquals(PHONE, login.getUser().getPhone());
        verify(userDb, never()).add(any());
    }

    @Test
    void shouldRegisterWhenPhoneAbsent() {
        when(userDb.queryByPhone(PHONE)).thenReturn(null);
        when(userDb.queryByPhoneIncludingDeleted(PHONE)).thenReturn(null);
        when(userDb.add(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity entity = invocation.getArgument(0);
            entity.setId(200L);
            return entity;
        });

        LoginDTO login = authCoreService.phoneLogin(PHONE, authProperties.getDefaultPassword());

        assertNotNull(login.getToken());
        assertEquals(200L, login.getUser().getId());
        assertEquals(PHONE, login.getUser().getPhone());
        assertFalse(login.getUser().isTeacher());
        verify(userDb).add(any(UserEntity.class));
    }

    @Test
    void shouldRejectDeletedPhoneWithoutRegister() {
        UserEntity deleted = new UserEntity();
        deleted.setId(300L);
        deleted.setPhone(PHONE);
        deleted.setDeleted(1);
        when(userDb.queryByPhone(PHONE)).thenReturn(null);
        when(userDb.queryByPhoneIncludingDeleted(PHONE)).thenReturn(deleted);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authCoreService.phoneLogin(PHONE, authProperties.getDefaultPassword()));

        assertEquals("11006", exception.getCode());
        verify(userDb, never()).add(any());
    }

    @Test
    void shouldRejectInvalidPhone() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authCoreService.phoneLogin("12345", authProperties.getDefaultPassword()));

        assertEquals("11001", exception.getCode());
        verify(userDb, never()).queryByPhone(any());
    }

    @Test
    void shouldRejectBlankPhone() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authCoreService.phoneLogin("  ", authProperties.getDefaultPassword()));

        assertEquals("11001", exception.getCode());
    }

    @Test
    void shouldRejectWrongPasswordBeforeUserLookup() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authCoreService.phoneLogin(PHONE, "wrong"));

        assertEquals("11005", exception.getCode());
        verify(userDb, never()).queryByPhone(any());
    }
}
