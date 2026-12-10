package cn.fish.cloud.classbuddy.web.advice;

import cn.fish.cloud.classbuddy.common.trace.LogTrace;
import cn.fish.cloud.classbuddy.common.trace.Trace;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 统一补充响应中的 traceId，便于前后端按链路排查问题。
 */
@RestControllerAdvice
public class TraceResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class selectedConverterType, ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof ResponseResult<?> result && result.getTraceId() == null) {
            LogTrace logTrace = Trace.LOG_TRACE.get();
            if (logTrace != null) {
                result.setTraceId(logTrace.getTraceId());
            }
        }
        return body;
    }
}
