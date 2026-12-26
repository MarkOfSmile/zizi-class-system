package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 入班申请响应。
 */
@Getter
@Setter
public class JoinRequestResponse {

    /** 申请 id */
    private Long id;

    /** 班级 id */
    private Long classId;

    /** 班级名称 */
    private String className;

    /** 申请学生用户 id */
    private Long userId;

    /** 申请填写的班内显示姓名 */
    private String displayName;

    /** 申请人手机号（老师端展示） */
    private String phone;

    /** 申请人昵称（老师端展示） */
    private String nickname;

    /** 状态：0 待处理，1 已同意，2 已拒绝 */
    private int status;

    /** 申请时间 */
    private LocalDateTime createdAt;

    /** 审批时间 */
    private LocalDateTime reviewedAt;
}
