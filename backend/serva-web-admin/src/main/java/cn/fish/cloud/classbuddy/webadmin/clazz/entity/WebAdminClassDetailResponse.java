package cn.fish.cloud.classbuddy.webadmin.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端班级详情响应：班级字段 + 成员列表。
 */
@Getter
@Setter
public class WebAdminClassDetailResponse extends WebAdminClassResponse {

    /** 班级教师，创建者在前 */
    private List<WebAdminClassTeacherResponse> teachers = new ArrayList<>();

    /** 成员列表（含待加入占位） */
    private List<WebAdminClassMemberResponse> members = new ArrayList<>();

    /** 班级已导入课本 */
    private List<WebAdminClassTextbookResponse> textbooks = new ArrayList<>();
}
