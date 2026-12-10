package cn.fish.cloud.classbuddy.common.exception;

/**
 * 业务错误码契约。
 *
 * <p>各业务域以枚举实现本接口，错误码按域分段，避免不同域之间取号冲突。</p>
 */
public interface ErrorCode {

    /**
     * 错误码。
     *
     * @return 字符串错误码
     */
    String getCode();

    /**
     * 面向用户的错误提示。
     *
     * @return 中文提示
     */
    String getMessage();
}
