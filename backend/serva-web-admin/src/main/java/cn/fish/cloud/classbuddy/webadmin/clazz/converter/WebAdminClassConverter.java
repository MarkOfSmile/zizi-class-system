package cn.fish.cloud.classbuddy.webadmin.clazz.converter;

import cn.fish.cloud.classbuddy.core.clazz.entity.ClassTextbookDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassDetailDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassMemberDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedClassTeacherDTO;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassMemberResponse;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassResponse;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassTeacherResponse;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassTextbookResponse;

/**
 * 管理端班级响应转换器。
 */
public final class WebAdminClassConverter {

    private WebAdminClassConverter() {
    }

    /**
     * 班级业务对象转响应。
     *
     * @param dto 班级业务对象
     * @return 班级响应；入参为空时返回 null
     */
    public static WebAdminClassResponse toResponse(ManagedClassDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminClassResponse response = new WebAdminClassResponse();
        fill(response, dto);
        return response;
    }

    /**
     * 班级详情业务对象转响应。
     *
     * @param dto 班级详情业务对象
     * @return 班级详情响应；入参为空时返回 null
     */
    public static WebAdminClassDetailResponse toDetailResponse(ManagedClassDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminClassDetailResponse response = new WebAdminClassDetailResponse();
        fill(response, dto);
        response.setTeachers(dto.getTeachers() == null ? null
                : dto.getTeachers().stream().map(WebAdminClassConverter::toTeacherResponse).toList());
        response.setMembers(dto.getMembers() == null ? null
                : dto.getMembers().stream().map(WebAdminClassConverter::toMemberResponse).toList());
        response.setTextbooks(dto.getTextbooks() == null ? java.util.List.of()
                : dto.getTextbooks().stream().map(WebAdminClassConverter::toTextbookResponse).toList());
        return response;
    }

    /**
     * 班级已导入课本业务对象转响应。
     *
     * @param dto 班级课本文对象
     * @return 班级课本响应；入参为空时返回 null
     */
    public static WebAdminClassTextbookResponse toTextbookResponse(ClassTextbookDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminClassTextbookResponse response = new WebAdminClassTextbookResponse();
        response.setId(dto.getId());
        response.setName(dto.getName());
        response.setGrade(dto.getGrade());
        response.setSemester(dto.getSemester());
        response.setUnitCount(dto.getUnitCount());
        response.setLessonCount(dto.getLessonCount());
        response.setImportedAt(dto.getImportedAt());
        return response;
    }

    /**
     * 教师业务对象转响应。
     *
     * @param dto 教师业务对象
     * @return 教师响应；入参为空时返回 null
     */
    public static WebAdminClassTeacherResponse toTeacherResponse(ManagedClassTeacherDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminClassTeacherResponse response = new WebAdminClassTeacherResponse();
        response.setUserId(dto.getUserId());
        response.setPhone(dto.getPhone());
        response.setNickname(dto.getNickname());
        response.setOwner(dto.isOwner());
        return response;
    }

    /**
     * 成员业务对象转响应。
     *
     * @param dto 成员业务对象
     * @return 成员响应；入参为空时返回 null
     */
    public static WebAdminClassMemberResponse toMemberResponse(ManagedClassMemberDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminClassMemberResponse response = new WebAdminClassMemberResponse();
        response.setId(dto.getId());
        response.setUserId(dto.getUserId());
        response.setDisplayName(dto.getDisplayName());
        response.setJoined(dto.isJoined());
        response.setJoinedAt(dto.getJoinedAt());
        response.setPhone(dto.getPhone());
        response.setNickname(dto.getNickname());
        return response;
    }

    private static void fill(WebAdminClassResponse response, ManagedClassDTO dto) {
        response.setId(dto.getId());
        response.setName(dto.getName());
        response.setTeacherId(dto.getTeacherId());
        response.setTeacherPhone(dto.getTeacherPhone());
        response.setTeacherNickname(dto.getTeacherNickname());
        response.setInviteCode(dto.getInviteCode());
        response.setMemberCount(dto.getMemberCount());
        response.setJoinedCount(dto.getJoinedCount());
        response.setCreatedAt(dto.getCreatedAt());
    }
}
