package cn.fish.cloud.classbuddy.common.exception;

import lombok.Getter;

import java.io.Serial;

/**
 * 业务异常：携带稳定的错误码与面向用户的提示。
 *
 * <p>由全局异常处理器统一转换为 {@code ResponseResult}，业务代码只需抛出，不做捕获与包装。</p>
 */
@Getter
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 业务错误码 */
    private final String code;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }
}
