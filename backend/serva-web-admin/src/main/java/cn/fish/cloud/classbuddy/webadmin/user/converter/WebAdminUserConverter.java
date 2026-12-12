package cn.fish.cloud.classbuddy.webadmin.user.converter;

import cn.fish.cloud.classbuddy.core.operations.entity.ManagedUserDTO;
import cn.fish.cloud.classbuddy.webadmin.user.entity.WebAdminUserResponse;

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
        response.setAdmin(dto.isAdmin());
        response.setTeacher(dto.isTeacher());
        response.setTeacherClassCount(dto.getTeacherClassCount());
        response.setStudentClassCount(dto.getStudentClassCount());
        response.setCreatedAt(dto.getCreatedAt());
        return response;
    }
}
