package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 其它作业报表：标签统计、提交/批改汇总与学生明细。
 */
@Getter
@Setter
public class OtherReportDTO {

    /** 统计标签及数量 */
    private List<OtherReportTagDTO> tags = new ArrayList<>();

    /** 本班已加入学生数 */
    private int studentCount;

    /** 已提交人数 */
    private int submittedCount;

    /** 已通过人数 */
    private int passedCount;

    /** 未通过人数 */
    private int failedCount;

    /** 待批改人数 */
    private int ungradedCount;

    /** 人工分平均分；无人工分时为 null */
    private Double averageScore;

    /** 学生明细，按姓名排序 */
    private List<OtherReportRowDTO> rows = new ArrayList<>();
}
