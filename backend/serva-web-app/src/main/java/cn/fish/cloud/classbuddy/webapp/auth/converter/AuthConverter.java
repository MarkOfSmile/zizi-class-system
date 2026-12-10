package cn.fish.cloud.classbuddy.webapp.auth.converter;

import cn.fish.cloud.classbuddy.core.auth.entity.LoginDTO;
import cn.fish.cloud.classbuddy.webapp.auth.entity.LoginResponse;
import cn.fish.cloud.classbuddy.webapp.user.converter.UserConverter;

/**
 * 登录响应转换器。
 */
public final class AuthConverter {

    private AuthConverter() {
    }

    /**
     * 登录业务对象转响应。
     *
     * @param dto 登录业务对象
     * @return 登录响应；入参为空时返回 null
     */
    public static LoginResponse toResponse(LoginDTO dto) {
        if (dto == null) {
            return null;
        }
        LoginResponse response = new LoginResponse();
        response.setToken(dto.getToken());
        response.setExpiresIn(dto.getExpiresIn());
        response.setUser(UserConverter.toResponse(dto.getUser()));
        return response;
    }
}
