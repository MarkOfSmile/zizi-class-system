package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 其它作业报表学生行。
 */
@Getter
@Setter
public class OtherReportRowDTO {

    /** 学生用户 id */
    private Long userId;

    /** 班内显示姓名 */
    private String displayName;

    /** 其它作业状态：0 未提交，1 待批改，2 通过，3 不通过 */
    private int status;

    /** 老师人工分 */
    private Integer manualScore;

    /** 提交时间 */
    private LocalDateTime submittedAt;
}
