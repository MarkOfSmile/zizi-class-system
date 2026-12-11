package cn.fish.cloud.classbuddy.core.user.support;

import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.user.entity.UserEntity;

/**
 * 用户对象转换器。
 */
public final class UserConverter {

    private UserConverter() {
    }

    /**
     * 实体转业务对象。
     *
     * @param entity 用户实体
     * @return 用户业务对象；入参为空时返回 null
     */
    public static UserDTO toDto(UserEntity entity) {
        if (entity == null) {
            return null;
        }
        UserDTO dto = new UserDTO();
        dto.setId(entity.getId());
        dto.setPhone(entity.getPhone());
        dto.setNickname(entity.getNickname());
        dto.setAdmin(entity.getIsAdmin() != null && entity.getIsAdmin() == 1);
        dto.setTeacher(entity.getIsTeacher() != null && entity.getIsTeacher() == 1);
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
