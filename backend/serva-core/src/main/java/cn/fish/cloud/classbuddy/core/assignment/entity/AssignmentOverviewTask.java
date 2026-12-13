package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 学生首页作业任务：一个读板块、一个背板块或一条其它作业。
 */
@Getter
@Setter
public class AssignmentOverviewTask {

    /** 任务类型：READ / RECITE / OTHER */
    private String type;

    /** 板块快照 id；其它作业为空 */
    private Long sectionId;

    /** 书上页码；其它作业为空 */
    private Integer pageNo;

    /** 板块编号；其它作业为空 */
    private String sectionCode;

    /** 板块标题；其它作业为空 */
    private String sectionTitle;

    /** 当前有效读次数；读任务填充 */
    private Integer readValidCount;

    /** 要求的有效读次数；读任务填充 */
    private Integer readRequiredCount;

    /** 是否完成：读/背任务填充，背表示是否达标 */
    private Boolean completed;

    /** 其它作业状态：0 未提交，1 待批改，2 通过，3 不通过；其它任务填充 */
    private Integer otherStatus;

    /** 其它作业人工分；其它任务填充 */
    private Integer manualScore;

    /** 其它作业说明；其它任务填充 */
    private String description;
}
