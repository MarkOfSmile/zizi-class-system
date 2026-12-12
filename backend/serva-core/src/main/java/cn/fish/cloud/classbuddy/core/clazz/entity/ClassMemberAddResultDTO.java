package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 按手机号添加班级成员的结果。
 */
@Getter
@Setter
public class ClassMemberAddResultDTO {

    /** 添加类型：teacher 或 student */
    private String type;

    /** 新增协作教师；type=teacher 时有值 */
    private ClassTeacherDTO teacher;

    /** 新增学生成员；type=student 时有值 */
    private ClassMemberDTO member;
}
