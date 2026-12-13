package cn.fish.cloud.classbuddy.core.assignment.entity;

import cn.fish.cloud.classbuddy.core.speech.entity.SpeechReportDTO;
import lombok.Getter;
import lombok.Setter;

/**
 * 提交一次整段录音后的结果与板块进度。
 */
@Getter
@Setter
public class AssignmentRecordingResultDTO {

    /** 本次录音记录 */
    private AssignmentRecordingDTO recording;

    /** 该板块当前有效读次数 */
    private int readValidCount;

    /** 该板块要求的有效读次数 */
    private int readRequiredCount;

    /** 该板块读是否完成 */
    private boolean readCompleted;

    /** 该板块背是否达标 */
    private boolean recitePassed;

    /** 本次完整报告 */
    private SpeechReportDTO report;
}
