package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 待批改书写任务业务对象。
 */
@Getter
@Setter
public class PendingWritingDTO {

    /** 作业 id */
    private Long homeworkId;

    /** 作业名称 */
    private String homeworkTitle;

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 学生成员 id */
    private Long memberId;

    /** 学生显示姓名 */
    private String studentName;

    /** 提交时间 */
    private LocalDateTime submittedAt;
}
