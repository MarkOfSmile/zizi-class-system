package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 完整评测报告中的音素（音标）结果。
 */
@Getter
@Setter
public class SpeechPhoneReportDTO {

    /** 实际发音音素 */
    private String phone;

    /** 参考音素 */
    private String referencePhone;

    /** 音素准确度，0~100；无法判定为空 */
    private Integer accuracy;

    /** 重音标记；无法判定为空 */
    private Integer stress;
}
