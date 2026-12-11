package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 学生加入班级命令。
 */
@Getter
@Setter
public class JoinClassCommand {

    /** 邀请码 */
    private String inviteCode;

    /** 学生自填姓名 */
    private String displayName;

    /** 认领的占位成员 id；为空表示作为新同学加入 */
    private Long claimedMemberId;
}
