package cn.fish.cloud.classbuddy.webadmin.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端班级改名请求。
 */
@Getter
@Setter
public class WebAdminClassNameRequest {

    /** 新班级名称 */
    private String name;
}
