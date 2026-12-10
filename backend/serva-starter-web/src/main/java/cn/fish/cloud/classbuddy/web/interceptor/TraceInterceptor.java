package cn.fish.cloud.classbuddy.web.interceptor;

import cn.fish.cloud.classbuddy.common.jwt.JWTUtils;
import cn.fish.cloud.classbuddy.common.trace.LogTrace;
import cn.fish.cloud.classbuddy.common.trace.Trace;
import cn.fish.cloud.classbuddy.common.trace.TraceConstants;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 链路追踪拦截器：为每个请求生成或透传 traceId，并写入请求级上下文。
 *
 * @author onethefish
 */
public class TraceInterceptor implements HandlerInterceptor {

    private static final String AUTHORIZATION_HEADER = "Authorization";

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    public boolean preHandle(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        String traceId = request.getHeader(TraceConstants.TRACE_ID);
        String traceApp = request.getHeader(TraceConstants.TRACE_APP);
        if (StrUtil.isBlank(traceId)) {
            traceId = IdUtil.getSnowflakeNextIdStr();
        }
        String token = resolveToken(request);
        String userCode = null;
        if (StrUtil.isNotBlank(token)) {
            userCode = JWTUtils.getUsernameFromToken(token);
        }
        LogTrace logTrace = new LogTrace();
        logTrace.setUserCode(userCode);
        logTrace.setTraceApp(StrUtil.isBlank(traceApp) ? null : traceApp);
        logTrace.setTraceId(traceId);
        Trace.LOG_TRACE.set(logTrace);
        response.setHeader(TraceConstants.TRACE_ID, traceId);
        return true;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                @NonNull Object handler, Exception ex) {
        Trace.LOG_TRACE.remove();
    }

    private String resolveToken(HttpServletRequest request) {
        String raw = request.getHeader(TraceConstants.TOKEN);
        if (StrUtil.isBlank(raw)) {
            raw = request.getHeader(AUTHORIZATION_HEADER);
        }
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        if (raw.startsWith(BEARER_PREFIX)) {
            return raw.substring(BEARER_PREFIX.length()).trim();
        }
        return raw.trim();
    }
}
