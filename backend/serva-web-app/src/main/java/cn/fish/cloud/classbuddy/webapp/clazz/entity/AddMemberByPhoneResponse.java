package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 按手机号添加班级成员响应。
 */
@Getter
@Setter
public class AddMemberByPhoneResponse {

    /** 添加类型：teacher 或 student */
    private String type;

    /** 新增协作教师 */
    private ClassTeacherResponse teacher;

    /** 新增学生成员 */
    private MemberResponse member;
}
