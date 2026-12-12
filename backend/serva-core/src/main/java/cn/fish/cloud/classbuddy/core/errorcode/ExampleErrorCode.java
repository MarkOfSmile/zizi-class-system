package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 示例业务错误码。
 *
 * <p>错误码按域分段：11xxx 用户与认证、12xxx 笔记、13xxx 文件；业务代码统一通过
 * {@link #toException()} 抛出，不在各层硬编码提示文案。</p>
 */
@Getter
public enum ExampleErrorCode implements ErrorCode {

    PHONE_INVALID("11001", "手机号格式不正确"),
    USER_NOT_FOUND("11002", "用户不存在"),

    NOTE_NOT_FOUND("12001", "笔记不存在或无权访问"),
    NOTE_TITLE_INVALID("12002", "笔记标题需为 1~100 个字符"),
    NOTE_CONTENT_TOO_LONG("12003", "笔记内容不能超过 5000 个字符"),
    NOTE_PAGE_INVALID("12004", "分页参数不合法"),
    NOTE_ATTACHMENT_INVALID("12005", "附件标识不合法"),

    FILE_EMPTY("13001", "上传文件不能为空"),
    FILE_NOT_FOUND("13002", "文件不存在"),
    FILE_READ_FAILED("13003", "文件读写失败"),
    UPLOAD_TOKEN_INVALID("13004", "上传登记凭证无效或已过期"),
    UPLOAD_MISMATCH("13005", "上传文件与登记信息不一致"),
    STORAGE_LINK_INVALID("13006", "存储直链无效或已过期");

    private final String code;

    private final String message;

    ExampleErrorCode(String code, String message) {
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
