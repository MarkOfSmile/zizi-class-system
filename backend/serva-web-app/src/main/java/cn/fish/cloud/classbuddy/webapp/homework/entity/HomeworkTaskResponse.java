package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 读/背任务状态响应。
 */
@Getter
@Setter
public class HomeworkTaskResponse {

    /** 任务类型：2 读，3 背 */
    private Integer taskType;

    /** 状态：0 未开始，1 进行中，2 已提交 */
    private Integer status;

    /** 已提交版本 */
    private Integer submittedVersion;

    /** 提交时间 */
    private LocalDateTime submittedAt;

    /** 已有结果句数 */
    private int attemptedSentences;

    /** 总句数 */
    private int totalSentences;
}
