package cn.fish.cloud.classbuddy.web.auth;

/**
 * 请求级登录用户上下文。
 *
 * <p>由 {@code TokenAuthInterceptor} 在请求进入时写入、请求结束时清理；业务代码只读取。
 * 异步线程需要显式传递时，由调用方自行复制 {@link AuthUser}。</p>
 */
public final class AuthContext {

    private static final ThreadLocal<AuthUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    /**
     * 写入当前请求的登录用户。
     *
     * @param user 登录用户
     */
    public static void set(AuthUser user) {
        HOLDER.set(user);
    }

    /**
     * 获取当前登录用户。
     *
     * @return 登录用户；未登录时返回 null
     */
    public static AuthUser get() {
        return HOLDER.get();
    }

    /**
     * 获取当前登录身份标识。
     *
     * @return 身份标识；未登录时返回 null
     */
    public static String getIdentity() {
        AuthUser user = HOLDER.get();
        return user == null ? null : user.getIdentity();
    }

    /**
     * 获取当前登录用户 id（身份标识为数字时）。
     *
     * @return 用户 id；未登录或身份标识非数字时返回 null
     */
    public static Long getUserId() {
        String identity = getIdentity();
        if (identity == null || identity.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(identity);
        }
        catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 清理当前线程上下文。
     */
    public static void clear() {
        HOLDER.remove();
    }
}
