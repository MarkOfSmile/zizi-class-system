package cn.fish.cloud.classbuddy.webapp.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 提交其它作业请求。
 */
@Getter
@Setter
public class OtherSubmitRequest {

    /** 学生说明（0~500 字） */
    private String note;
}
