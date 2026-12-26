package cn.fish.cloud.classbuddy.core.operations.support;

import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDetailDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassMemberDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassTeacherDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDetailDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserAdminRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;

import java.util.List;

/**
 * 管理端用户/班级对象转换器。
 */
public final class OperationsConverter {

    private OperationsConverter() {
    }

    /**
     * 用户分页投影转业务对象。
     *
     * @param row 用户分页投影
     * @return 管理端用户业务对象；入参为空时返回 null
     */
    public static ManagedUserDTO toManagedUser(UserAdminRow row) {
        if (row == null) {
            return null;
        }
        ManagedUserDTO dto = new ManagedUserDTO();
        dto.setId(row.getId());
        dto.setPhone(row.getPhone());
        dto.setNickname(row.getNickname());
        dto.setMemberNames(row.getMemberNames());
        dto.setAdmin(isSet(row.getIsAdmin()));
        dto.setTeacher(isSet(row.getIsTeacher()));
        dto.setTeacherClassCount(row.getTeacherClassCount() == null ? 0 : row.getTeacherClassCount());
        dto.setStudentClassCount(row.getStudentClassCount() == null ? 0 : row.getStudentClassCount());
        dto.setCreatedAt(row.getCreatedAt());
        return dto;
    }

    /**
     * 用户业务对象与班级名称列表转详情业务对象。
     *
     * @param base              用户业务对象
     * @param studentClassNames 所在班级名称
     * @param teacherClassNames 任教班级名称
     * @return 管理端用户详情；入参为空时返回 null
     */
    public static ManagedUserDetailDTO toManagedUserDetail(ManagedUserDTO base,
                                                           List<String> studentClassNames,
                                                           List<String> teacherClassNames) {
        if (base == null) {
            return null;
        }
        ManagedUserDetailDTO dto = new ManagedUserDetailDTO();
        dto.setId(base.getId());
        dto.setPhone(base.getPhone());
        dto.setNickname(base.getNickname());
        dto.setMemberNames(base.getMemberNames());
        dto.setAdmin(base.isAdmin());
        dto.setTeacher(base.isTeacher());
        dto.setTeacherClassCount(base.getTeacherClassCount());
        dto.setStudentClassCount(base.getStudentClassCount());
        dto.setCreatedAt(base.getCreatedAt());
        dto.setStudentClassNames(studentClassNames == null ? List.of() : List.copyOf(studentClassNames));
        dto.setTeacherClassNames(teacherClassNames == null ? List.of() : List.copyOf(teacherClassNames));
        return dto;
    }

    /**
     * 班级分页投影转业务对象。
     *
     * @param row 班级分页投影
     * @return 管理端班级业务对象；入参为空时返回 null
     */
    public static ManagedClassDTO toManagedClass(ClassAdminRow row) {
        if (row == null) {
            return null;
        }
        ManagedClassDTO dto = new ManagedClassDTO();
        fillClass(dto, row);
        return dto;
    }

    /**
     * 班级分页投影与成员列表转详情业务对象。
     *
     * @param row     班级分页投影
     * @param teachers 教师列表
     * @param members 成员列表
     * @return 管理端班级详情；入参为空时返回 null
     */
    public static ManagedClassDetailDTO toManagedClassDetail(ClassAdminRow row,
                                                             List<ManagedClassTeacherDTO> teachers,
                                                             List<ManagedClassMemberDTO> members) {
        if (row == null) {
            return null;
        }
        ManagedClassDetailDTO dto = new ManagedClassDetailDTO();
        fillClass(dto, row);
        dto.setTeachers(teachers == null ? List.of() : List.copyOf(teachers));
        dto.setMembers(members == null ? List.of() : List.copyOf(members));
        return dto;
    }

    /**
     * 成员实体与用户实体转业务对象。
     *
     * @param member 成员实体
     * @param user   学生用户实体，占位/已删除时为空
     * @return 成员业务对象；入参为空时返回 null
     */
    public static ManagedClassMemberDTO toManagedMember(ClassMemberEntity member, UserEntity user) {
        if (member == null) {
            return null;
        }
        ManagedClassMemberDTO dto = new ManagedClassMemberDTO();
        dto.setId(member.getId());
        dto.setUserId(member.getUserId());
        dto.setDisplayName(member.getDisplayName());
        dto.setJoined(member.getJoined() != null && member.getJoined() == 1);
        dto.setJoinedAt(member.getJoinedAt());
        dto.setPhone(user == null ? null : user.getPhone());
        dto.setNickname(user == null ? null : user.getNickname());
        return dto;
    }

    private static void fillClass(ManagedClassDTO dto, ClassAdminRow row) {
        dto.setId(row.getId());
        dto.setName(row.getName());
        dto.setTeacherId(row.getTeacherId());
        dto.setTeacherPhone(row.getTeacherPhone());
        dto.setTeacherNickname(row.getTeacherNickname());
        dto.setInviteCode(row.getInviteCode());
        dto.setMemberCount(row.getMemberCount() == null ? 0 : row.getMemberCount());
        dto.setJoinedCount(row.getJoinedCount() == null ? 0 : row.getJoinedCount());
        dto.setCreatedAt(row.getCreatedAt());
    }

    private static boolean isSet(Integer value) {
        return value != null && value == 1;
    }
}
