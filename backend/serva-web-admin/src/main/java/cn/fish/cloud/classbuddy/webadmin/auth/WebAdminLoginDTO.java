package cn.fish.cloud.classbuddy.webadmin.auth;

/**
 * 管理端登录结果。
 *
 * @param token     访问令牌
 * @param expiresIn 有效期（秒）
 * @param username  登录账号
 */
public record WebAdminLoginDTO(String token, int expiresIn, String username) {
}
