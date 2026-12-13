package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 其它作业报表标签及对应统计数量。
 */
@Getter
@Setter
public class OtherReportTagDTO {

    /** 标签名称 */
    private String name;

    /** 该标签下的已提交人数 */
    private int count;
}
