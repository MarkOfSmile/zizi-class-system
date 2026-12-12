package cn.fish.cloud.classbuddy.webadmin.user.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 设置/取消教师标记请求。
 */
@Getter
@Setter
public class WebAdminTeacherRequest {

    /** true 设为老师，false 取消老师 */
    private Boolean teacher;
}
