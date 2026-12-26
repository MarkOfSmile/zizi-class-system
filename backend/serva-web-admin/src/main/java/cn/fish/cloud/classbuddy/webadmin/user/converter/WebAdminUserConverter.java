package cn.fish.cloud.classbuddy.webadmin.user.converter;

import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDTO;
import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDetailDTO;
import cn.fish.cloud.classbuddy.webadmin.user.entity.WebAdminUserDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.user.entity.WebAdminUserResponse;

import java.util.List;

/**
 * 管理端用户响应转换器。
 */
public final class WebAdminUserConverter {

    private WebAdminUserConverter() {
    }

    /**
     * 业务对象转响应。
     *
     * @param dto 管理端用户业务对象
     * @return 用户响应；入参为空时返回 null
     */
    public static WebAdminUserResponse toResponse(ManagedUserDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminUserResponse response = new WebAdminUserResponse();
        response.setId(dto.getId());
        response.setPhone(dto.getPhone());
        response.setNickname(dto.getNickname());
        response.setMemberNames(dto.getMemberNames());
        response.setAdmin(dto.isAdmin());
        response.setTeacher(dto.isTeacher());
        response.setTeacherClassCount(dto.getTeacherClassCount());
        response.setStudentClassCount(dto.getStudentClassCount());
        response.setCreatedAt(dto.getCreatedAt());
        return response;
    }

    /**
     * 用户详情业务对象转响应。
     *
     * @param dto 管理端用户详情业务对象
     * @return 用户详情响应；入参为空时返回 null
     */
    public static WebAdminUserDetailResponse toDetailResponse(ManagedUserDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminUserDetailResponse response = new WebAdminUserDetailResponse();
        fill(response, dto);
        response.setStudentClassNames(dto.getStudentClassNames() == null ? null
                : List.copyOf(dto.getStudentClassNames()));
        response.setTeacherClassNames(dto.getTeacherClassNames() == null ? null
                : List.copyOf(dto.getTeacherClassNames()));
        return response;
    }

    private static void fill(WebAdminUserResponse response, ManagedUserDTO dto) {
        response.setId(dto.getId());
        response.setPhone(dto.getPhone());
        response.setNickname(dto.getNickname());
        response.setMemberNames(dto.getMemberNames());
        response.setAdmin(dto.isAdmin());
        response.setTeacher(dto.isTeacher());
        response.setTeacherClassCount(dto.getTeacherClassCount());
        response.setStudentClassCount(dto.getStudentClassCount());
        response.setCreatedAt(dto.getCreatedAt());
    }
}
