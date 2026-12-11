package cn.fish.cloud.classbuddy.webapp.user.converter;

import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;
import cn.fish.cloud.classbuddy.webapp.user.entity.UserResponse;

/**
 * 用户响应转换器。
 */
public final class UserConverter {

    private UserConverter() {
    }

    /**
     * 业务对象转响应。
     *
     * @param dto 用户业务对象
     * @return 用户响应；入参为空时返回 null
     */
    public static UserResponse toResponse(UserDTO dto) {
        if (dto == null) {
            return null;
        }
        UserResponse response = new UserResponse();
        response.setId(dto.getId());
        response.setPhone(dto.getPhone());
        response.setNickname(dto.getNickname());
        response.setAdmin(dto.isAdmin());
        response.setTeacher(dto.isTeacher());
        response.setCreatedAt(dto.getCreatedAt());
        return response;
    }
}
