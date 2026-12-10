package cn.fish.cloud.classbuddy.web.interceptor;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.jwt.JWTConstants;
import cn.fish.cloud.classbuddy.common.jwt.JWTUtils;
import cn.fish.cloud.classbuddy.web.auth.AuthContext;
import cn.fish.cloud.classbuddy.web.auth.AuthUser;
import cn.fish.cloud.classbuddy.web.auth.TokenAuthProperties;
import cn.fish.cloud.classbuddy.web.response.StatusEnum;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

/**
 * 令牌鉴权拦截器：解析 JWT 并写入请求级登录用户上下文。
 *
 * <p>统一使用 {@code ResponseResult} 的 JWT 错误码返回，不抛 401 HTTP 状态，便于前端统一处理。</p>
 */
public class TokenAuthInterceptor implements HandlerInterceptor {

    private static final String RAW_TOKEN_HEADER = "token";

    private final TokenAuthProperties properties;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public TokenAuthInterceptor(TokenAuthProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        // CORS 预检不携带令牌，放行后由跨域配置响应；实际请求仍会校验令牌。
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!properties.isEnabled() || isExcluded(request.getRequestURI())) {
            return true;
        }
        String token = resolveToken(request);
        if (StrUtil.isBlank(token)) {
            throw new BusinessException(StatusEnum.JWT_ERROR.getCode(), "未登录或登录已过期");
        }
        Map<String, Object> claims;
        try {
            claims = JWTUtils.unSign(token);
        }
        catch (TokenExpiredException e) {
            throw new BusinessException(StatusEnum.JWT_EXPIRE.getCode(), "登录已过期，请重新登录");
        }
        catch (JWTVerificationException | IllegalArgumentException e) {
            throw new BusinessException(StatusEnum.JWT_ERROR.getCode(), "登录凭证无效，请重新登录");
        }
        String type = MapUtil.getStr(claims, JWTConstants.TYPE);
        if (StrUtil.isNotBlank(properties.getRequiredType()) && !properties.getRequiredType().equals(type)) {
            throw new BusinessException(StatusEnum.JWT_ERROR.getCode(), "登录凭证类型不正确");
        }
        AuthContext.set(new AuthUser(MapUtil.getStr(claims, JWTConstants.JWT_IDENTITY), type));
        return true;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                @NonNull Object handler, Exception ex) {
        AuthContext.clear();
    }

    /**
     * 解析请求头中的令牌，兼容标准 Authorization 与直接 token 头。
     */
    private String resolveToken(HttpServletRequest request) {
        String raw = request.getHeader(properties.getHeader());
        if (StrUtil.isBlank(raw)) {
            raw = request.getHeader(RAW_TOKEN_HEADER);
        }
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String prefix = properties.getTokenPrefix();
        if (StrUtil.isNotBlank(prefix) && raw.startsWith(prefix)) {
            return raw.substring(prefix.length()).trim();
        }
        return raw.trim();
    }

    private boolean isExcluded(String uri) {
        for (String pattern : properties.getExcludePaths()) {
            if (pathMatcher.match(pattern, uri)) {
                return true;
            }
        }
        return false;
    }
}
