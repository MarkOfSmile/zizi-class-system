package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 用户与权限错误码。
 *
 * <p>11xxx 段承载认证与用户域错误码；11xxx 中 11001/11002 见 {@link ExampleErrorCode}，
 * 本枚举登记权限、管理端登录与用户管理相关错误码。</p>
 */
@Getter
public enum UserErrorCode implements ErrorCode {

    ADMIN_REQUIRED("11003", "无管理员权限"),
    TEACHER_REQUIRED("11004", "无老师权限"),
    LOGIN_FAILED("11005", "账号或密码错误"),
    ACCOUNT_DISABLED("11006", "账号已停用"),
    HAS_CLASSES("11007", "该用户名下有班级，请先处理班级"),
    PAGE_INVALID("11008", "分页参数不合法");

    private final String code;

    private final String message;

    UserErrorCode(String code, String message) {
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