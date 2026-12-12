package cn.fish.cloud.classbuddy.webadmin.auth;

import cn.fish.cloud.classbuddy.common.jwt.JWTUtils;
import cn.fish.cloud.classbuddy.core.errorcode.UserErrorCode;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 管理端固定账号认证服务。
 *
 * <p>账号密码来自 {@code serva.web-admin.*}；校验失败统一返回 11005，不区分账号不存在与密码错误；
 * 比较使用常量时间算法，避免时序侧信道。</p>
 */
@Service
@RequiredArgsConstructor
public class WebAdminAuthService {

    private final WebAdminAuthProperties properties;

    /**
     * 校验固定账号并签发管理端令牌。
     *
     * @param username 账号
     * @param password 密码
     * @return 登录结果
     */
    public WebAdminLoginDTO login(String username, String password) {
        String expectedUsername = properties.getUsername();
        String expectedPassword = properties.getPassword();
        boolean usernameMatches = constantTimeEquals(username, expectedUsername);
        boolean passwordMatches = constantTimeEquals(password, expectedPassword);
        if (StrUtil.isBlank(expectedUsername) || StrUtil.isBlank(expectedPassword)
                || !usernameMatches || !passwordMatches) {
            throw UserErrorCode.LOGIN_FAILED.toException();
        }
        String token = JWTUtils.createToken(expectedUsername, properties.getTokenType(),
                properties.getTokenExpirySeconds());
        return new WebAdminLoginDTO(token, properties.getTokenExpirySeconds(), expectedUsername);
    }

    /**
     * 常量时间比较两个字符串；空值按空串处理。
     */
    private static boolean constantTimeEquals(String actual, String expected) {
        byte[] left = (actual == null ? "" : actual).getBytes(StandardCharsets.UTF_8);
        byte[] right = (expected == null ? "" : expected).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(left, right);
    }
}
