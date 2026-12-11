package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 班级名称请求（新建/改名共用）。
 */
@Getter
@Setter
public class ClassNameRequest {

    /** 班级名称 */
    private String name;
}
