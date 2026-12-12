package cn.fish.cloud.classbuddy.webadmin.auth.controller;

import cn.fish.cloud.classbuddy.web.auth.AuthContext;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webadmin.auth.WebAdminAuthService;
import cn.fish.cloud.classbuddy.webadmin.auth.converter.WebAdminAuthConverter;
import cn.fish.cloud.classbuddy.webadmin.auth.entity.WebAdminLoginRequest;
import cn.fish.cloud.classbuddy.webadmin.auth.entity.WebAdminLoginResponse;
import cn.fish.cloud.classbuddy.webadmin.auth.entity.WebAdminMeResponse;
import cn.fish.cloud.classbuddy.webadmin.common.WebAdminGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Web 管理端认证接口。
 */
@RestController
@RequestMapping("/api/v1/web-admin/auth")
@RequiredArgsConstructor
public class WebAdminAuthController extends BaseController {

    private final WebAdminAuthService webAdminAuthService;

    private final WebAdminGuard webAdminGuard;

    /**
     * 固定账号登录。
     *
     * @param request 账号密码
     * @return 令牌与有效期
     */
    @PostMapping("/login")
    public ResponseResult<WebAdminLoginResponse> login(
            @RequestBody(required = false) WebAdminLoginRequest request) {
        WebAdminLoginRequest body = request == null ? new WebAdminLoginRequest() : request;
        return result(WebAdminAuthConverter.toResponse(
                webAdminAuthService.login(body.getUsername(), body.getPassword())));
    }

    /**
     * 校验当前令牌并返回登录账号。
     *
     * @return 当前账号
     */
    @GetMapping("/me")
    public ResponseResult<WebAdminMeResponse> me() {
        webAdminGuard.requireAdmin();
        return result(new WebAdminMeResponse(AuthContext.getIdentity()));
    }
}
