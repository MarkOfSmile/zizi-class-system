package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 加入班级结果。
 */
@Getter
@Setter
public class JoinClassResultDTO {

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 加入后的成员 */
    private ClassMemberDTO member;
}
