package cn.fish.cloud.classbuddy.core.operations.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端班级详情：班级字段 + 成员列表。
 */
@Getter
@Setter
public class ManagedClassDetailDTO extends ManagedClassDTO {

    /** 班级教师，创建者在前 */
    private List<ManagedClassTeacherDTO> teachers = new ArrayList<>();

    /** 成员列表（含待加入占位），按姓名排序键升序 */
    private List<ManagedClassMemberDTO> members = new ArrayList<>();
}
