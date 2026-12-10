package cn.fish.cloud.classbuddy.core.errorcode;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 教材域错误码（15xxx）：课本、课文、句子、示范音频、时间轴、分页与朗读记录。
 */
@Getter
public enum TextbookErrorCode implements ErrorCode {

    TEXTBOOK_NOT_FOUND("15001", "课本不存在或无权访问"),
    TEXTBOOK_EXISTS("15002", "该册课本已存在"),
    TEXTBOOK_GRADE_OR_SEMESTER_INVALID("15003", "年级或册次不合法"),
    LESSON_NOT_FOUND("15004", "课文不存在或无权访问"),
    LESSON_UNIT_NAME_INVALID("15005", "单元名称不合法"),
    LESSON_TITLE_INVALID("15006", "课文标题不合法"),
    LESSON_CONTENT_INVALID("15007", "课文正文或句子不合法"),
    LESSON_SENTENCE_INVALID("15008", "句子内容不合法"),
    AUDIO_FORMAT_NOT_SUPPORTED("15009", "示范音频格式或大小不支持"),
    AUDIO_PROCESS_FAILED("15010", "示范音频处理失败"),
    AUDIO_TIMING_INVALID("15011", "时间轴参数不合法"),
    AUDIO_NOT_READY("15012", "示范音频准备中"),
    PAGE_INVALID("15013", "分页参数不合法"),
    READING_RECORD_NOT_FOUND("15014", "朗读记录不存在或无权访问");

    private final String code;

    private final String message;

    TextbookErrorCode(String code, String message) {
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