package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 加入班级预览：班级名称与可认领的占位姓名。
 */
@Getter
@Setter
public class JoinPreviewDTO {

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 可认领的占位成员 */
    private List<ClassMemberDTO> placeholders = new ArrayList<>();
}
