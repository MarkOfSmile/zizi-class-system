package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 班级教师响应。
 */
@Getter
@Setter
public class ClassTeacherResponse {

    /** 教师用户 id */
    private Long userId;

    /** 显示姓名 */
    private String displayName;

    /** 手机号 */
    private String phone;

    /** 是否班级创建者 */
    private boolean owner;
}
