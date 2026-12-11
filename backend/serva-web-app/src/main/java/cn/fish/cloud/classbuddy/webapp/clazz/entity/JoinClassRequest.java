package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 学生加入班级请求。
 */
@Getter
@Setter
public class JoinClassRequest {

    /** 邀请码 */
    private String inviteCode;

    /** 学生填写姓名 */
    private String displayName;

    /** 认领的占位成员 id */
    private Long claimedMemberId;
}
