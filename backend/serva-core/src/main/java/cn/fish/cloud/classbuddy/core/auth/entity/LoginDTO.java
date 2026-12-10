package cn.fish.cloud.classbuddy.core.auth.entity;

import cn.fish.cloud.classbuddy.core.user.entity.UserDTO;
import lombok.Getter;
import lombok.Setter;

/**
 * 登录结果。
 */
@Getter
@Setter
public class LoginDTO {

    /** 访问令牌 */
    private String token;

    /** 令牌有效期（秒） */
    private int expiresIn;

    /** 登录用户 */
    private UserDTO user;
}
