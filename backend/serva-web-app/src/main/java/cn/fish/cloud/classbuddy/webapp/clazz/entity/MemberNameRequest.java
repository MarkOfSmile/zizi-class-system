package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 成员姓名请求（添加占位/改名共用）。
 */
@Getter
@Setter
public class MemberNameRequest {

    /** 学生姓名 */
    private String displayName;
}
