package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 班级详情业务对象：摘要字段 + 名单。
 */
@Getter
@Setter
public class ClassDetailDTO extends ClassSummaryDTO {

    /** 班级教师，创建者在前 */
    private List<ClassTeacherDTO> teachers = new ArrayList<>();

    /** 学生名单（含待加入占位），按姓名排序键升序 */
    private List<ClassMemberDTO> members = new ArrayList<>();
}
