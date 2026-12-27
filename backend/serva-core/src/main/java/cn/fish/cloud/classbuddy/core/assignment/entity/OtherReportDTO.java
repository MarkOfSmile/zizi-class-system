package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 其它作业报表：标签统计、提交汇总与学生明细。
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

    /** 学生明细，按姓名排序 */
    private List<OtherReportRowDTO> rows = new ArrayList<>();
}
