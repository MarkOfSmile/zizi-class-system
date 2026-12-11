package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 目标班级简要信息。
 */
@Getter
@Setter
public class ClassBriefDTO {

    /** 班级 id */
    private Long id;

    /** 班级名称 */
    private String name;
}
