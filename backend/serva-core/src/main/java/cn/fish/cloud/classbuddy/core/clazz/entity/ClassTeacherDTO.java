package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 班级教师业务对象。
 */
@Getter
@Setter
public class ClassTeacherDTO {

    /** 教师用户 id */
    private Long userId;

    /** 显示姓名（昵称，缺省为手机号） */
    private String displayName;

    /** 手机号 */
    private String phone;

    /** 是否班级创建者 */
    private boolean owner;
}
