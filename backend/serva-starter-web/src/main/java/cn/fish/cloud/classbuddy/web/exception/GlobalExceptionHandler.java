package cn.fish.cloud.classbuddy.web.exception;


import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.trace.LogTrace;
import cn.fish.cloud.classbuddy.common.trace.Trace;
import cn.fish.cloud.classbuddy.web.request.RequestContext;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.websocket.DecodeException;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.Level;
import org.springframework.boot.autoconfigure.web.servlet.MultipartProperties;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.StringJoiner;

/**
 * 定义全局异常处理
 *
 * @author onethefish
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final MultipartProperties multipartProperties;

    public GlobalExceptionHandler(MultipartProperties multipartProperties) {
        this.multipartProperties = multipartProperties;
    }

    /**
     * 处理业务异常：保留业务错误码，返回可读提示。
     *
     * @param ex {@link BusinessException}
     * @return {@link ResponseResult}
     */
    @ExceptionHandler({BusinessException.class})
    public Object handleBusinessException(BusinessException ex) {
        log.warn("traceId:{},url:{}; business exception: code={}, message={}",
                currentTraceId(), requestUri(), ex.getCode(), ex.getMessage());
        return ResponseResult.response(ex.getCode(), ex.getMessage());
    }

    /**
     * 处理不存在的路由：保持 HTTP 404，不包装成统一响应的成功状态。
     *
     * <p>被下线的接口与拼错的路径都落到这里；前端按 HTTP 状态识别「接口不存在」。</p>
     *
     * @param ex 路由不存在异常
     * @return 空响应体 404
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleNoResourceFound(NoResourceFoundException ex) {
        log.warn("traceId:{},url:{}; resource not found", currentTraceId(), requestUri());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    /**
     * 处理路径存在但方法不支持的请求：保持 HTTP 405。
     *
     * <p>被删除的读接口若在同一路径上仍有其它方法，会落到这里而不是 404。</p>
     *
     * @param ex 方法不支持异常
     * @return 空响应体 405
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        log.warn("traceId:{},url:{}; method not supported: {}", currentTraceId(), requestUri(), ex.getMethod());
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).build();
    }

    /**
     * 处理所有未知异常
     *
     * @param e {@link Exception}
     * @return {@link ResponseResult}
     */
    @ExceptionHandler({Exception.class})
    public Object handleException(Exception e) {
        String traceId = currentTraceId();
        //不管如何，先打印异常信息
        log.error(MessageFormat.format("traceId:{0}; {1}", traceId, e.getMessage()), e);
        if (e instanceof HttpRequestMethodNotSupportedException) {
            HttpServletRequest request = RequestContext.getRequest();
            if (null != request) {
                log.error("traceId:" + traceId + ", exception url:" + request.getRequestURI() + "; Method:" + request.getMethod(), e);
            }
        }
        else if (e.getCause() instanceof DecodeException) {
            //feign请求结果失败异常
            return ResponseResult.error(e.getCause().getMessage());
        }
        //返回到页面
        return ResponseResult.error("系统异常，请查看日志");
    }

    /**
     * 处理通用异常 CommonException
     *
     * @param ex {@link CommonException}
     * @return {@link ResponseResult}
     */
    @ExceptionHandler({CommonException.class})
    public Object handleCommonException(CommonException ex) {
        Level level = ex.getLevel();
        String traceId = currentTraceId();
        if (Level.WARN.equals(level)) {
            log.warn("traceId:{},url:{}; common exception:{}", traceId, requestUri(), ex.getMessage());
        }
        if (Level.ERROR.equals(level)) {
            log.error("traceId:{},url:{}; common exception:{}", traceId, requestUri(), ex.getMessage(), ex);
        }
        return ResponseResult.error(ex.getMessage());
    }


    @ExceptionHandler({IllegalArgumentException.class})
    public Object handleIllegalArgumentException(IllegalArgumentException ex) {
        log.error("traceId:{}; IllegalArgumentException", currentTraceId(), ex);
        return ResponseResult.error(ex.getMessage());
    }

    @ExceptionHandler({DecodeException.class})
    public Object handleFeignDecodeException(DecodeException ex) {
        log.error("traceId:{}; DecodeException", currentTraceId(), ex);
        return ResponseResult.error(ex.getMessage());
    }

    /**
     * 校验 Bean信息 使用上面两个都可以的，后面跟上一个BindResult，这样非常不方便，统一起来处理
     *
     * @param exception {@link MethodArgumentNotValidException}
     * @return {@link ResponseResult}
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Object handleMethodArgumentNotValidException(Exception exception) {
        log.error("traceId:{}; Param valid error", currentTraceId(), exception);
        BindingResult bindResult = null;
        if (exception instanceof BindException bindException) {
            bindResult = bindException.getBindingResult();
        }
        String msg = null;
        if (bindResult != null && bindResult.hasErrors()) {
            List<String> toSort = new ArrayList<>();
            for (ObjectError objectError : bindResult.getAllErrors()) {
                String defaultMessage = objectError.getDefaultMessage();
                toSort.add(defaultMessage);
            }
            toSort.sort(Comparator.reverseOrder());
            StringJoiner joiner = new StringJoiner(";", "", "");
            for (String defaultMessage : toSort) {
                joiner.add(defaultMessage);
            }
            msg = joiner.toString();
        }
        return ResponseResult.error(msg);
    }

    @ExceptionHandler({MaxUploadSizeExceededException.class})
    public Object handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
        String maxMega = multipartProperties.getMaxFileSize().toMegabytes() + "MB";
        log.error("traceId:{}; Upload or import file exceeds the maximum size", currentTraceId(), ex);
        return ResponseResult.error("文件上传超过大小:" + maxMega);
    }

    /**
     * 当前请求链路 id。
     */
    private String currentTraceId() {
        LogTrace logTrace = Trace.LOG_TRACE.get();
        return logTrace == null ? null : logTrace.getTraceId();
    }

    /**
     * 当前请求地址；非 Web 线程返回 null。
     */
    private String requestUri() {
        HttpServletRequest request = RequestContext.getRequest();
        return request == null ? null : request.getRequestURI();
    }
}
