package cn.fish.cloud.classbuddy.core.assignment.entity;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生一次读/背录音结果：总分、三维度、完整报告与是否达标。
 */
@Getter
@Setter
public class AssignmentRecordingDTO {

    /** 录音记录 id */
    private Long id;

    /** 模式：1 读，2 背 */
    private int mode;

    /** 系统评测总分，0~100 */
    private int systemScore;

    /** 老师修改后的总分；为空表示未改分 */
    private Integer teacherScore;

    /** 当前总分：老师改分优先 */
    private int currentScore;

    /** 发音准确度，0~100 */
    private Integer accuracy;

    /** 流利度，0~100 */
    private Integer fluency;

    /** 完整度，0~100 */
    private Integer completion;

    /** 提交时间 */
    private LocalDateTime submittedAt;

    /** 当前总分是否达到对应分数线 */
    private boolean passed;

    /** 完整报告；历史记录无法解析时为空 */
    private SpeechReportDTO report;
}
