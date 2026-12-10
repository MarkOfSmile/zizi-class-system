package cn.fish.cloud.classbuddy.web.auth;

import lombok.Getter;

/**
 * 当前登录用户：由 JWT 载荷解析得到的最小身份信息。
 */
@Getter
public class AuthUser {

    /** 用户身份标识（服务端签发令牌时写入） */
    private final String identity;

    /** 令牌类型（如 app、admin） */
    private final String type;

    public AuthUser(String identity, String type) {
        this.identity = identity;
        this.type = type;
    }
}
