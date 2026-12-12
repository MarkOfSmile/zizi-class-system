package cn.fish.cloud.classbuddy.webadmin.auth.converter;

import cn.fish.cloud.classbuddy.webadmin.auth.WebAdminLoginDTO;
import cn.fish.cloud.classbuddy.webadmin.auth.entity.WebAdminLoginResponse;

/**
 * 管理端认证响应转换器。
 */
public final class WebAdminAuthConverter {

    private WebAdminAuthConverter() {
    }

    /**
     * 登录结果转响应。
     *
     * @param dto 登录结果
     * @return 登录响应；入参为空时返回 null
     */
    public static WebAdminLoginResponse toResponse(WebAdminLoginDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminLoginResponse response = new WebAdminLoginResponse();
        response.setToken(dto.token());
        response.setExpiresIn(dto.expiresIn());
        response.setUsername(dto.username());
        return response;
    }
}
