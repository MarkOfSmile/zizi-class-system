package cn.fish.cloud.classbuddy.core.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 班级成员业务对象。
 */
@Getter
@Setter
public class ClassMemberDTO {

    /** 成员 id */
    private Long id;

    /** 学生用户 id；待加入为空 */
    private Long userId;

    /** 班内显示姓名 */
    private String displayName;

    /** 是否已加入 */
    private boolean joined;

    /** 加入时间 */
    private LocalDateTime joinedAt;

    /** 是否存在待完成作业；未加入为 false */
    private boolean pendingHomework;
}
