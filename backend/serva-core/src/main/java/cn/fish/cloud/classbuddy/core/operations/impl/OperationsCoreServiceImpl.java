package cn.fish.cloud.classbuddy.core.operations.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.clazz.ClazzCoreService;
import cn.fish.cloud.classbuddy.core.clazz.entity.ClassTextbookDTO;
import cn.fish.cloud.classbuddy.core.errorcode.ClassErrorCode;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.errorcode.UserErrorCode;
import cn.fish.cloud.classbuddy.core.operations.OperationsCoreService;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDetailDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassMemberDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassTeacherDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDetailDTO;
import cn.fish.cloud.classbuddy.core.operations.support.OperationsConverter;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassJoinRequestDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTeacherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTeacherEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.UserDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 管理端编排服务实现。
 */
@Service
@RequiredArgsConstructor
public class OperationsCoreServiceImpl implements OperationsCoreService {

    private static final long MAX_PAGE_SIZE = 100;

    private final UserDb userDb;

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final ClassTeacherDb classTeacherDb;

    private final ClassJoinRequestDb classJoinRequestDb;

    private final ClazzCoreService clazzCoreService;

    private final TransactionTemplate transactionTemplate;

    @Override
    public PageData<ManagedUserDTO> listUsers(String keyword, long pageNum, long pageSize) {
        validatePage(pageNum, pageSize);
        return userDb.queryAdminPage(normalizeKeyword(keyword), pageNum, pageSize)
                .map(OperationsConverter::toManagedUser);
    }

    @Override
    public ManagedUserDetailDTO userDetail(Long userId) {
        ManagedUserDTO user = requireManagedUser(userId);
        return OperationsConverter.toManagedUserDetail(user,
                classDb.queryStudentClassNames(userId),
                classDb.queryTeacherClassNames(userId));
    }

    @Override
    public ManagedUserDTO setTeacher(Long userId, boolean teacher) {
        UserEntity user = requireUser(userId);
        if (!teacher && hasTeachingClasses(userId)) {
            throw UserErrorCode.HAS_CLASSES.toException();
        }
        user.setIsTeacher(teacher ? 1 : 0);
        userDb.update(user);
        return requireManagedUser(userId);
    }

    @Override
    public void deleteUser(Long userId) {
        requireUser(userId);
        if (hasTeachingClasses(userId)) {
            throw UserErrorCode.HAS_CLASSES.toException();
        }
        transactionTemplate.executeWithoutResult(status -> {
            classMemberDb.removeByUserId(userId);
            classTeacherDb.removeByUser(userId);
            classJoinRequestDb.removeByUserId(userId);
            if (userDb.remove(userId) == 0) {
                throw ExampleErrorCode.USER_NOT_FOUND.toException();
            }
        });
    }

    @Override
    public PageData<ManagedClassDTO> listClasses(String keyword, long pageNum, long pageSize) {
        validatePage(pageNum, pageSize);
        return classDb.queryAdminPage(normalizeKeyword(keyword), pageNum, pageSize)
                .map(OperationsConverter::toManagedClass);
    }

    @Override
    public ManagedClassDetailDTO classDetail(Long classId) {
        requireClass(classId);
        ClassAdminRow row = requireAdminClassRow(classId);
        List<ClassMemberEntity> members = classMemberDb.queryByClass(classId);
        List<Long> userIds = members.stream()
                .map(ClassMemberEntity::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, UserEntity> users = new HashMap<>();
        for (UserEntity user : userDb.queryByIds(userIds)) {
            users.put(user.getId(), user);
        }
        List<ManagedClassMemberDTO> memberDtos = members.stream()
                .map(member -> OperationsConverter.toManagedMember(member, users.get(member.getUserId())))
                .toList();
        List<ManagedClassTeacherDTO> teachers = new ArrayList<>();
        ManagedClassTeacherDTO owner = new ManagedClassTeacherDTO();
        owner.setUserId(row.getTeacherId());
        owner.setPhone(row.getTeacherPhone());
        owner.setNickname(row.getTeacherNickname());
        owner.setOwner(true);
        teachers.add(owner);
        List<ClassTeacherEntity> relations = classTeacherDb.queryByClass(classId);
        if (!relations.isEmpty()) {
            List<Long> teacherIds = relations.stream()
                    .map(ClassTeacherEntity::getUserId)
                    .distinct()
                    .toList();
            Map<Long, UserEntity> teacherUsers = new HashMap<>();
            for (UserEntity user : userDb.queryByIds(teacherIds)) {
                teacherUsers.put(user.getId(), user);
            }
            for (ClassTeacherEntity relation : relations) {
                UserEntity user = teacherUsers.get(relation.getUserId());
                if (user == null) {
                    continue;
                }
                ManagedClassTeacherDTO teacher = new ManagedClassTeacherDTO();
                teacher.setUserId(user.getId());
                teacher.setPhone(user.getPhone());
                teacher.setNickname(user.getNickname());
                teacher.setOwner(false);
                teachers.add(teacher);
            }
        }
        ManagedClassDetailDTO detail = OperationsConverter.toManagedClassDetail(row, teachers, memberDtos);
        List<ClassTextbookDTO> textbooks = clazzCoreService.listClassTextbooks(classId);
        detail.setTextbooks(textbooks == null ? List.of() : textbooks);
        return detail;
    }

    @Override
    public ManagedClassDTO renameClass(Long classId, String name) {
        ClassEntity entity = requireClass(classId);
        clazzCoreService.rename(entity.getTeacherId(), classId, name);
        return OperationsConverter.toManagedClass(requireAdminClassRow(classId));
    }

    @Override
    public ManagedClassDTO regenerateInviteCode(Long classId) {
        ClassEntity entity = requireClass(classId);
        clazzCoreService.regenerateInviteCode(entity.getTeacherId(), classId);
        return OperationsConverter.toManagedClass(requireAdminClassRow(classId));
    }

    @Override
    public void deleteClass(Long classId) {
        ClassEntity entity = requireClass(classId);
        clazzCoreService.delete(entity.getTeacherId(), classId);
    }

    @Override
    public List<ClassTextbookDTO> importClassTextbooks(Long classId, List<Long> textbookIds) {
        requireClass(classId);
        return clazzCoreService.importClassTextbooks(classId, textbookIds);
    }

    @Override
    public void removeClassTextbook(Long classId, Long textbookId) {
        requireClass(classId);
        clazzCoreService.removeClassTextbook(classId, textbookId);
    }

    private boolean hasTeachingClasses(Long userId) {
        return classDb.countByTeacher(userId) > 0 || classTeacherDb.countByUser(userId) > 0;
    }

    private UserEntity requireUser(Long userId) {
        UserEntity user = userId == null ? null : userDb.queryById(userId);
        if (user == null) {
            throw ExampleErrorCode.USER_NOT_FOUND.toException();
        }
        return user;
    }

    private ManagedUserDTO requireManagedUser(Long userId) {
        UserAdminRow row = userDb.queryAdminById(userId);
        if (row == null) {
            throw ExampleErrorCode.USER_NOT_FOUND.toException();
        }
        return OperationsConverter.toManagedUser(row);
    }

    private ClassEntity requireClass(Long classId) {
        ClassEntity entity = classId == null ? null : classDb.queryById(classId);
        if (entity == null) {
            throw ClassErrorCode.CLASS_NOT_FOUND.toException();
        }
        return entity;
    }

    private ClassAdminRow requireAdminClassRow(Long classId) {
        ClassAdminRow row = classDb.queryAdminById(classId);
        if (row == null) {
            throw ClassErrorCode.CLASS_NOT_FOUND.toException();
        }
        return row;
    }

    private static String normalizeKeyword(String keyword) {
        return StrUtil.isBlank(keyword) ? null : keyword.trim();
    }

    private static void validatePage(long pageNum, long pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw UserErrorCode.PAGE_INVALID.toException();
        }
    }
}
