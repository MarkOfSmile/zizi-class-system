package cn.fish.cloud.classbuddy.webapp.clazz.controller;

import cn.fish.cloud.classbuddy.core.clazz.ClazzCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.clazz.converter.ClassConverter;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.AddMemberByPhoneRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.AddMemberByPhoneResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassDetailResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassNameRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinRequestResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.MemberNameRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.MemberResponse;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 老师侧班级接口：建班、名单、邀请码与删班。
 */
@RestController
@RequestMapping("/api/v1/teacher/classes")
@RequiredArgsConstructor
public class TeacherClassController extends BaseController {

    private final ClazzCoreService clazzCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 我的班级列表。
     *
     * @return 班级列表
     */
    @GetMapping
    public ResponseResult<List<ClassResponse>> list() {
        teacherGuard.requireTeacher();
        return result(clazzCoreService.listForTeacher(CurrentUser.id()).stream()
                .map(ClassConverter::toResponse)
                .toList());
    }

    /**
     * 新建班级。
     *
     * @param request 班级名称
     * @return 新建后的班级摘要
     */
    @PostMapping
    public ResponseResult<ClassResponse> create(@RequestBody(required = false) ClassNameRequest request) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toResponse(
                clazzCoreService.create(CurrentUser.id(), request == null ? null : request.getName())));
    }

    /**
     * 班级详情与名单。
     *
     * @param id 班级 id
     * @return 班级详情
     */
    @GetMapping("/{id}")
    public ResponseResult<ClassDetailResponse> detail(@PathVariable Long id) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toDetailResponse(
                clazzCoreService.detailForTeacher(CurrentUser.id(), id)));
    }

    /**
     * 修改班级名称。
     *
     * @param id      班级 id
     * @param request 新名称
     * @return 修改后的班级摘要
     */
    @PutMapping("/{id}")
    public ResponseResult<ClassResponse> rename(@PathVariable Long id,
                                                @RequestBody(required = false) ClassNameRequest request) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toResponse(
                clazzCoreService.rename(CurrentUser.id(), id, request == null ? null : request.getName())));
    }

    /**
     * 删除班级。
     *
     * @param id 班级 id
     * @return 空响应
     */
    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        teacherGuard.requireTeacher();
        clazzCoreService.delete(CurrentUser.id(), id);
        return result();
    }

    /**
     * 重新生成邀请码。
     *
     * @param id 班级 id
     * @return 修改后的班级摘要
     */
    @PostMapping("/{id}/invite-code")
    public ResponseResult<ClassResponse> regenerateInviteCode(@PathVariable Long id) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toResponse(clazzCoreService.regenerateInviteCode(CurrentUser.id(), id)));
    }

    /**
     * 同意入班申请，将申请人加入班级。
     *
     * @param id        班级 id
     * @param requestId 申请 id
     * @return 已同意的申请
     */
    @PostMapping("/{id}/join-requests/{requestId}/approve")
    public ResponseResult<JoinRequestResponse> approveJoinRequest(@PathVariable Long id,
                                                                  @PathVariable Long requestId) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toJoinRequestResponse(
                clazzCoreService.approveJoinRequest(CurrentUser.id(), id, requestId)));
    }

    /**
     * 拒绝入班申请。
     *
     * @param id        班级 id
     * @param requestId 申请 id
     * @return 已拒绝的申请
     */
    @PostMapping("/{id}/join-requests/{requestId}/reject")
    public ResponseResult<JoinRequestResponse> rejectJoinRequest(@PathVariable Long id,
                                                                 @PathVariable Long requestId) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toJoinRequestResponse(
                clazzCoreService.rejectJoinRequest(CurrentUser.id(), id, requestId)));
    }

    /**
     * 添加待加入占位学生。
     *
     * @param id      班级 id
     * @param request 学生姓名
     * @return 新建成员
     */
    @PostMapping("/{id}/members")
    public ResponseResult<MemberResponse> addMember(@PathVariable Long id,
                                                    @RequestBody(required = false) MemberNameRequest request) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toMemberResponse(clazzCoreService.addPlaceholder(CurrentUser.id(), id,
                request == null ? null : request.getDisplayName())));
    }

    /**
     * 按手机号添加班级成员：教师加入为协作教师，普通用户加入为学生。
     *
     * @param id      班级 id
     * @param request 手机号与可选姓名
     * @return 添加结果
     */
    @PostMapping("/{id}/members/by-phone")
    public ResponseResult<AddMemberByPhoneResponse> addMemberByPhone(
            @PathVariable Long id,
            @RequestBody(required = false) AddMemberByPhoneRequest request) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toAddMemberResponse(clazzCoreService.addMemberByPhone(
                CurrentUser.id(), id,
                request == null ? null : request.getPhone(),
                request == null ? null : request.getDisplayName())));
    }

    /**
     * 移出协作教师。
     *
     * @param id     班级 id
     * @param userId 教师用户 id
     * @return 空响应
     */
    @DeleteMapping("/{id}/teachers/{userId}")
    public ResponseResult<Void> removeTeacher(@PathVariable Long id, @PathVariable Long userId) {
        teacherGuard.requireTeacher();
        clazzCoreService.removeTeacher(CurrentUser.id(), id, userId);
        return result();
    }

    /**
     * 修改成员显示姓名。
     *
     * @param id       班级 id
     * @param memberId 成员 id
     * @param request  新姓名
     * @return 修改后的成员
     */
    @PutMapping("/{id}/members/{memberId}")
    public ResponseResult<MemberResponse> renameMember(@PathVariable Long id,
                                                       @PathVariable Long memberId,
                                                       @RequestBody(required = false) MemberNameRequest request) {
        teacherGuard.requireTeacher();
        return result(ClassConverter.toMemberResponse(clazzCoreService.renameMember(CurrentUser.id(), id, memberId,
                request == null ? null : request.getDisplayName())));
    }

    /**
     * 移出成员。
     *
     * @param id       班级 id
     * @param memberId 成员 id
     * @return 空响应
     */
    @DeleteMapping("/{id}/members/{memberId}")
    public ResponseResult<Void> removeMember(@PathVariable Long id, @PathVariable Long memberId) {
        teacherGuard.requireTeacher();
        clazzCoreService.removeMember(CurrentUser.id(), id, memberId);
        return result();
    }
}
