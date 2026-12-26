package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 学生申请加入班级命令。
 */
@Getter
@Setter
public class JoinApplyCommand {

    /** 目标班级 id */
    private Long classId;

    /** 学生填写的班内显示姓名 */
    private String displayName;
}
