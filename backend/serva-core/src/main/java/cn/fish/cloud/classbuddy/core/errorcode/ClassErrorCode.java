package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 班级与学生成员错误码（14xxx）：班级、邀请码、成员与分页。
 */
@Getter
public enum ClassErrorCode implements ErrorCode {

    CLASS_NOT_FOUND("14001", "班级不存在或无权访问"),
    CLASS_NAME_INVALID("14002", "请填写班级名称（不超过20个字）"),
    CLASS_NAME_EXISTS("14003", "班级名称已存在"),
    CLASS_LIMIT_REACHED("14004", "班级数量已达上限"),
    MEMBER_LIMIT_REACHED("14005", "班级人数已达上限"),
    INVITE_CODE_INVALID("14006", "邀请码无效，请向老师确认"),
    ALREADY_IN_CLASS("14007", "你已在该班级"),
    MEMBER_NOT_FOUND("14008", "成员不存在或无权访问"),
    MEMBER_NAME_INVALID("14009", "请填写学生姓名（不超过20个字）"),
    PLACEHOLDER_CLAIMED("14010", "该姓名已被认领，请刷新后重试"),
    PAGE_INVALID("14011", "分页参数不合法"),
    TEACHER_ALREADY_IN_CLASS("14012", "该教师已在班级中"),
    TEACHER_LIMIT_REACHED("14013", "班级教师数量已达上限"),
    USER_ALREADY_IN_CLASS("14014", "该用户已在班级中"),
    TEACHER_NOT_FOUND("14015", "班级教师不存在"),
    JOIN_REQUEST_EXISTS("14016", "已提交申请，请等待老师同意"),
    JOIN_REQUEST_NOT_FOUND("14017", "入班申请不存在或已处理"),
    CLASS_TEXTBOOK_REQUIRED("14018", "请选择要导入的课本");

    private final String code;

    private final String message;

    ClassErrorCode(String code, String message) {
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
