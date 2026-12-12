package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 语音评测域错误码（18xxx）：评测凭证签发与评测结果解析。
 */
@Getter
public enum SpeechErrorCode implements ErrorCode {

    EVAL_SERVICE_UNAVAILABLE("18002", "评测服务暂时不可用"),
    AUDIO_NOT_RECOGNIZED("18003", "没听清，请再试一次"),
    EVAL_PARAM_INVALID("18006", "评测参数不合法"),
    CREDENTIAL_RATE_LIMITED("18007", "评测凭证获取过于频繁"),
    EVAL_RESULT_INVALID("18008", "评测结果不合法");

    private final String code;

    private final String message;

    SpeechErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 构造对应的业务异常。
     *
     * @return 业务异常
     */
    public BusinessException toException() {
        return new BusinessException(this);
    }
}