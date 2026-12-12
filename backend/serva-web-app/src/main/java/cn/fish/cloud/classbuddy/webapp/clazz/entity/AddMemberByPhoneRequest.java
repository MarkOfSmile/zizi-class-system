package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 按手机号添加班级成员请求。
 */
@Getter
@Setter
public class AddMemberByPhoneRequest {

    /** 目标用户手机号 */
    private String phone;

    /** 学生显示姓名，可为空 */
    private String displayName;
}
