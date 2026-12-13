package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生首页作业聚合：已加入班级、课本预览与跨班作业任务。
 */
@Getter
@Setter
public class AssignmentOverviewDTO {

    /** 已加入班级及待完成数 */
    private List<AssignmentOverviewClass> classes = new ArrayList<>();

    /** 课本预览；没有可见作业时为空 */
    private AssignmentTextbookPreview textbook;

    /** 跨班作业（按发布时间倒序） */
    private List<AssignmentOverviewItem> items = new ArrayList<>();
}
