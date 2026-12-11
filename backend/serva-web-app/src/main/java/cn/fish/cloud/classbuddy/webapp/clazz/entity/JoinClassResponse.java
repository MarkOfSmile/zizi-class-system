package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 加入班级响应。
 */
@Getter
@Setter
public class JoinClassResponse {

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 加入后的成员 */
    private MemberResponse member;
}
