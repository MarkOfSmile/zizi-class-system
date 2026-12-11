package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 作业错误码（16xxx）：发布、快照、评测、听力、读/背提交与书写。
 */
@Getter
public enum HomeworkErrorCode implements ErrorCode {

    HOMEWORK_NOT_FOUND("16001", "作业不存在或无权访问"),
    HOMEWORK_PARAM_INVALID("16002", "作业参数不合法"),
    HOMEWORK_LESSON_COUNT_INVALID("16003", "请选择 1~20 篇课文"),
    HOMEWORK_LESSON_DUPLICATED("16004", "同一篇课文不能重复选择"),
    TASK_STATUS_INVALID("16005", "作业任务当前状态不允许该操作"),
    TASK_NOT_COMPLETED("16006", "读/背任务未完成"),
    EVAL_PARAM_INVALID("16007", "评测参数不合法"),
    WRITING_PHOTO_INVALID("16008", "书写照片格式或大小不支持"),
    WRITING_NOT_SUBMITTED("16009", "写任务尚未提交"),
    WRITING_GRADE_INVALID("16010", "写任务批改参数不合法"),
    HOMEWORK_NOT_EDITABLE("16011", "作业不可编辑"),
    PAGE_INVALID("16012", "作业列表分页不合法"),
    LESSON_SNAPSHOT_UNAVAILABLE("16013", "课文快照或音频不可用");

    private final String code;

    private final String message;

    HomeworkErrorCode(String code, String message) {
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
