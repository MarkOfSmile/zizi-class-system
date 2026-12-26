package cn.fish.cloud.classbuddy.webadmin.user.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端用户详情响应：用户字段 + 所在班级名称 + 任教班级名称。
 */
@Getter
@Setter
public class WebAdminUserDetailResponse extends WebAdminUserResponse {

    /** 所在班级名称（已加入且未删除，创建时间倒序） */
    private List<String> studentClassNames = new ArrayList<>();

    /** 任教班级名称（创建或协作且未删除，创建时间倒序） */
    private List<String> teacherClassNames = new ArrayList<>();
}
