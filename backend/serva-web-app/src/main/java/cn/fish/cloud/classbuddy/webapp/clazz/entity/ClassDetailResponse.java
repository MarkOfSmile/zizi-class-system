package cn.fish.cloud.classbuddy.webapp.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 班级详情响应：摘要字段 + 作业概况 + 名单。
 */
@Getter
@Setter
public class ClassDetailResponse extends ClassResponse {

    /** 班级教师，创建者在前 */
    private List<ClassTeacherResponse> teachers = new ArrayList<>();

    /** 成员名单（含待加入占位） */
    private List<MemberResponse> members = new ArrayList<>();

    /** 待处理入班申请，按申请时间升序 */
    private List<JoinRequestResponse> joinRequests = new ArrayList<>();

    /** 班级已导入课本 */
    private List<ClassTextbookResponse> textbooks = new ArrayList<>();

    /** 本班目标作业数 */
    private long assignmentCount;

    /** 存在待完成作业的学生数 */
    private long pendingCount;

    /** 最近一次作业发布时间；无作业时为 null */
    private LocalDateTime latestAssignmentAt;
}
