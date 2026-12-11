package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 周汇总错误码（19xxx）：汇总查询、周期、生成与分页。
 */
@Getter
public enum SummaryErrorCode implements ErrorCode {

    SUMMARY_NOT_FOUND("19001", "周汇总不存在或无权访问"),
    WEEK_INVALID("19002", "周汇总周期不合法"),
    GENERATE_FAILED("19003", "周汇总生成失败"),
    PAGE_INVALID("19004", "周汇总分页不合法"),
    DETAIL_UNAVAILABLE("19005", "周汇总详情不可用");

    private final String code;

    private final String message;

    SummaryErrorCode(String code, String message) {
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
