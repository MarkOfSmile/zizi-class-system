package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 目标班级简要响应。
 */
@Getter
@Setter
public class ClassBriefResponse {

    /** 班级 id */
    private Long id;

    /** 班级名称 */
    private String name;
}
