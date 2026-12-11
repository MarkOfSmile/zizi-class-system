package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 学生班级作业摘要业务对象。
 */
@Getter
@Setter
public class HomeworkSummaryDTO {

    /** 作业 id */
    private Long id;

    /** 当前班级 id */
    private Long classId;

    /** 作业名称 */
    private String title;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 听状态：0 未开始，1 进行中，2 已完成 */
    private Integer listenStatus;

    /** 读状态 */
    private Integer readStatus;

    /** 背状态 */
    private Integer reciteStatus;

    /** 写状态 */
    private Integer writeStatus;

    /** 是否有听任务 */
    private boolean hasListen;

    /** 已达标的读句数 */
    private int readAttempted;

    /** 读句总数 */
    private int readTotal;

    /** 已达标的背句数 */
    private int reciteAttempted;

    /** 背句总数 */
    private int reciteTotal;
}
