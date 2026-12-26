package cn.fish.cloud.classbuddy.core.operations;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.clazz.ClazzCoreService;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassSummaryDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDetailDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDetailDTO;
import cn.fish.cloud.classbuddy.core.operations.impl.OperationsCoreServiceImpl;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassJoinRequestDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTeacherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.UserDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 管理端编排服务单元测试：分页边界、教师标记、删除级联与班级归属。
 */
@ExtendWith(MockitoExtension.class)
class OperationsCoreServiceImplTest {

    private static final long USER_ID = 5L;

    private static final long CLASS_ID = 10L;

    private static final long TEACHER_ID = 9L;

    @Mock
    private UserDb userDb;

    @Mock
    private ClassDb classDb;

    @Mock
    private ClassMemberDb classMemberDb;

    @Mock
    private ClassTeacherDb classTeacherDb;

    @Mock
    private ClassJoinRequestDb classJoinRequestDb;

    @Mock
    private ClazzCoreService clazzCoreService;

    @Mock
    private TransactionTemplate transactionTemplate;

    private OperationsCoreServiceImpl operationsCoreService;

    @BeforeEach
    void setUp() {
        operationsCoreService = new OperationsCoreServiceImpl(userDb, classDb, classMemberDb,
                classTeacherDb, classJoinRequestDb, clazzCoreService, transactionTemplate);
    }

    @Test
    void shouldRejectInvalidPage() {
        assertEquals("11008", assertThrows(BusinessException.class,
                () -> operationsCoreService.listUsers(null, 0, 20)).getCode());
        assertEquals("11008", assertThrows(BusinessException.class,
                () -> operationsCoreService.listClasses(null, 1, 101)).getCode());
    }

    @Test
    void shouldListUsersWithTrimmedKeyword() {
        UserAdminRow row = userRow(true, false, 0L, 2L);
        row.setMemberNames("张同学");
        when(userDb.queryAdminPage("张", 1, 20)).thenReturn(PageData.of(List.of(row), 1, 20, 1));

        PageData<ManagedUserDTO> page = operationsCoreService.listUsers(" 张 ", 1, 20);

        assertEquals(1, page.getRecords().size());
        assertEquals("13800138000", page.getRecords().get(0).getPhone());
        assertTrue(page.getRecords().get(0).isAdmin());
        assertFalse(page.getRecords().get(0).isTeacher());
        assertEquals("张同学", page.getRecords().get(0).getMemberNames());
        assertEquals(2L, page.getRecords().get(0).getStudentClassCount());
    }

    @Test
    void shouldReturnUserDetailWithClassNames() {
        when(userDb.queryAdminById(USER_ID)).thenReturn(userRow(false, true, 1L, 2L));
        when(classDb.queryStudentClassNames(USER_ID)).thenReturn(List.of("三年级一班", "四年级二班"));
        when(classDb.queryTeacherClassNames(USER_ID)).thenReturn(List.of("五年级一班"));

        ManagedUserDetailDTO detail = operationsCoreService.userDetail(USER_ID);

        assertEquals("13800138000", detail.getPhone());
        assertTrue(detail.isTeacher());
        assertEquals(List.of("三年级一班", "四年级二班"), detail.getStudentClassNames());
        assertEquals(List.of("五年级一班"), detail.getTeacherClassNames());
    }

    @Test
    void shouldRejectMissingUserDetail() {
        when(userDb.queryAdminById(USER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> operationsCoreService.userDetail(USER_ID));

        assertEquals("11002", exception.getCode());
    }

    @Test
    void shouldRejectCancelTeacherWhenHasClasses() {
        when(userDb.queryById(USER_ID)).thenReturn(user());
        when(classDb.countByTeacher(USER_ID)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> operationsCoreService.setTeacher(USER_ID, false));

        assertEquals("11007", exception.getCode());
        verify(userDb, never()).update(any());
    }

    @Test
    void shouldRejectCancelTeacherWhenOnlyCoTeaches() {
        when(userDb.queryById(USER_ID)).thenReturn(user());
        when(classDb.countByTeacher(USER_ID)).thenReturn(0L);
        when(classTeacherDb.countByUser(USER_ID)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> operationsCoreService.setTeacher(USER_ID, false));

        assertEquals("11007", exception.getCode());
        verify(userDb, never()).update(any());
    }

    @Test
    void shouldSetTeacher() {
        UserEntity user = user();
        when(userDb.queryById(USER_ID)).thenReturn(user);
        when(userDb.update(user)).thenReturn(1);
        when(userDb.queryAdminById(USER_ID)).thenReturn(userRow(false, true, 1L, 0L));

        ManagedUserDTO dto = operationsCoreService.setTeacher(USER_ID, true);

        assertEquals(1, user.getIsTeacher());
        assertTrue(dto.isTeacher());
        assertEquals(1L, dto.getTeacherClassCount());
    }

    @Test
    void shouldRejectDeleteUserWhenHasClasses() {
        when(userDb.queryById(USER_ID)).thenReturn(user());
        when(classDb.countByTeacher(USER_ID)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> operationsCoreService.deleteUser(USER_ID));

        assertEquals("11007", exception.getCode());
        verify(userDb, never()).remove(any());
        verify(classMemberDb, never()).removeByUserId(any());
    }

    @Test
    void shouldDeleteUserAndMemberships() {
        when(userDb.queryById(USER_ID)).thenReturn(user());
        when(classDb.countByTeacher(USER_ID)).thenReturn(0L);
        when(userDb.remove(USER_ID)).thenReturn(1);
        runTransaction();

        operationsCoreService.deleteUser(USER_ID);

        verify(classMemberDb).removeByUserId(USER_ID);
        verify(classTeacherDb).removeByUser(USER_ID);
        verify(classJoinRequestDb).removeByUserId(USER_ID);
        verify(userDb).remove(USER_ID);
    }

    @Test
    void shouldListClasses() {
        ClassAdminRow row = classRow();
        when(classDb.queryAdminPage(null, 1, 20)).thenReturn(PageData.of(List.of(row), 1, 20, 1));

        PageData<ManagedClassDTO> page = operationsCoreService.listClasses(null, 1, 20);

        assertEquals(1, page.getRecords().size());
        assertEquals("三年级一班", page.getRecords().get(0).getName());
        assertEquals("13900139000", page.getRecords().get(0).getTeacherPhone());
        assertEquals(3L, page.getRecords().get(0).getMemberCount());
    }

    @Test
    void shouldFillMemberPhoneInClassDetail() {
        when(classDb.queryById(CLASS_ID)).thenReturn(classEntity());
        when(classDb.queryAdminById(CLASS_ID)).thenReturn(classRow());
        ClassMemberEntity joined = member(1L, 7L, "小明", 1);
        ClassMemberEntity placeholder = member(2L, null, "小红", 0);
        when(classMemberDb.queryByClass(CLASS_ID)).thenReturn(List.of(joined, placeholder));
        UserEntity student = new UserEntity();
        student.setId(7L);
        student.setPhone("13800138001");
        student.setNickname("小明");
        when(userDb.queryByIds(List.of(7L))).thenReturn(List.of(student));

        ManagedClassDetailDTO detail = operationsCoreService.classDetail(CLASS_ID);

        assertEquals(2, detail.getMembers().size());
        assertEquals("13800138001", detail.getMembers().get(0).getPhone());
        assertNull(detail.getMembers().get(1).getPhone());
    }

    @Test
    void shouldRenameClassWithActualTeacher() {
        when(classDb.queryById(CLASS_ID)).thenReturn(classEntity());
        when(clazzCoreService.rename(TEACHER_ID, CLASS_ID, "新名称")).thenReturn(new ClassSummaryDTO());
        when(classDb.queryAdminById(CLASS_ID)).thenReturn(classRow());

        ManagedClassDTO dto = operationsCoreService.renameClass(CLASS_ID, "新名称");

        assertEquals("三年级一班", dto.getName());
        verify(clazzCoreService).rename(TEACHER_ID, CLASS_ID, "新名称");
    }

    @Test
    void shouldRegenerateInviteCodeWithActualTeacher() {
        when(classDb.queryById(CLASS_ID)).thenReturn(classEntity());
        when(clazzCoreService.regenerateInviteCode(TEACHER_ID, CLASS_ID)).thenReturn(new ClassSummaryDTO());
        when(classDb.queryAdminById(CLASS_ID)).thenReturn(classRow());

        operationsCoreService.regenerateInviteCode(CLASS_ID);

        verify(clazzCoreService).regenerateInviteCode(TEACHER_ID, CLASS_ID);
    }

    @Test
    void shouldDeleteClassWithActualTeacher() {
        when(classDb.queryById(CLASS_ID)).thenReturn(classEntity());

        operationsCoreService.deleteClass(CLASS_ID);

        verify(clazzCoreService).delete(TEACHER_ID, CLASS_ID);
    }

    @Test
    void shouldRejectMissingClass() {
        when(classDb.queryById(CLASS_ID)).thenReturn(null);

        assertEquals("14001", assertThrows(BusinessException.class,
                () -> operationsCoreService.classDetail(CLASS_ID)).getCode());
    }

    private void runTransaction() {
        doAnswer(invocation -> {
            Consumer<TransactionStatus> action = invocation.getArgument(0);
            action.accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
    }

    private static UserEntity user() {
        UserEntity user = new UserEntity();
        user.setId(USER_ID);
        user.setPhone("13800138000");
        user.setNickname("用户8000");
        return user;
    }

    private static UserAdminRow userRow(boolean admin, boolean teacher, long teacherClassCount,
                                        long studentClassCount) {
        UserAdminRow row = new UserAdminRow();
        row.setId(USER_ID);
        row.setPhone("13800138000");
        row.setNickname("用户8000");
        row.setIsAdmin(admin ? 1 : 0);
        row.setIsTeacher(teacher ? 1 : 0);
        row.setTeacherClassCount(teacherClassCount);
        row.setStudentClassCount(studentClassCount);
        return row;
    }

    private static ClassEntity classEntity() {
        ClassEntity entity = new ClassEntity();
        entity.setId(CLASS_ID);
        entity.setTeacherId(TEACHER_ID);
        entity.setName("三年级一班");
        entity.setInviteCode("ABCDEFGH");
        return entity;
    }

    private static ClassAdminRow classRow() {
        ClassAdminRow row = new ClassAdminRow();
        row.setId(CLASS_ID);
        row.setName("三年级一班");
        row.setTeacherId(TEACHER_ID);
        row.setTeacherPhone("13900139000");
        row.setTeacherNickname("王老师");
        row.setInviteCode("ABCDEFGH");
        row.setMemberCount(3L);
        row.setJoinedCount(2L);
        return row;
    }

    private static ClassMemberEntity member(long id, Long userId, String displayName, int joined) {
        ClassMemberEntity member = new ClassMemberEntity();
        member.setId(id);
        member.setClassId(CLASS_ID);
        member.setUserId(userId);
        member.setDisplayName(displayName);
        member.setJoined(joined);
        return member;
    }
}
