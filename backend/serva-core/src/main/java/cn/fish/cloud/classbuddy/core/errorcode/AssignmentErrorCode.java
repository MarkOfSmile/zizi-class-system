package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 新作业模型错误码（16xxx）：发布、板块快照、读/背录音、其它作业与周汇总。
 */
@Getter
public enum AssignmentErrorCode implements ErrorCode {

    ASSIGNMENT_NOT_FOUND("16014", "作业不存在或无权访问"),
    ASSIGNMENT_PARAM_INVALID("16015", "作业参数不合法"),
    ASSIGNMENT_SECTION_REQUIRED("16016", "请至少选一段读或背"),
    ASSIGNMENT_CLASS_NOT_OWNED("16017", "只能给自己创建的班级发布作业"),
    ASSIGNMENT_LESSON_LIMIT("16018", "一次作业最多 20 篇课文"),
    ASSIGNMENT_SECTION_DUPLICATE("16019", "同一板块不能重复选择"),
    ASSIGNMENT_TAG_INVALID("16020", "统计标签最多 5 个，每个 1~10 字"),
    ASSIGNMENT_OTHER_DESCRIPTION_INVALID("16021", "其它作业说明不能超过 500 字"),
    ASSIGNMENT_DUE_INVALID("16022", "请选择有效的截止时间"),
    ASSIGNMENT_NOT_EDITABLE("16023", "作业当前不可修改"),
    CONTENT_UNAVAILABLE("16024", "教材内容暂不可用"),
    LESSON_CONTENT_NOT_FOUND("16025", "课文内容不存在"),
    RECORDING_NOT_FOUND("16026", "录音记录不存在"),
    RECORDING_PARAM_INVALID("16027", "评测结果不合法"),
    OTHER_CLOSED("16028", "作业已截止，不能修改"),
    OTHER_FILE_LIMIT("16029", "最多上传 5 份附件"),
    OTHER_FILE_INVALID("16030", "附件格式或大小不支持"),
    OTHER_NOT_SUBMITTED("16031", "其它作业尚未提交"),
    GRADE_INVALID("16032", "批改参数不合法"),
    SCORE_INVALID("16033", "总分必须在 0~100 之间"),
    OTHER_FILE_NOT_FOUND("16034", "附件不存在");

    private final String code;

    private final String message;

    AssignmentErrorCode(String code, String message) {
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
