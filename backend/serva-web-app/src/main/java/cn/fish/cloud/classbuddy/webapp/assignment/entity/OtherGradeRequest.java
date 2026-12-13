package cn.fish.cloud.classbuddy.webapp.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 老师批改其它作业请求。
 */
@Getter
@Setter
public class OtherGradeRequest {

    /** 是否通过 */
    private Boolean passed;

    /** 人工分，0~100；可为空表示不打分 */
    private Integer score;
}
