package cn.fish.cloud.classbuddy.webapp.clazz.controller;

import cn.fish.cloud.classbuddy.core.clazz.ClazzCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.clazz.converter.ClassConverter;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassTextbookResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.ClassSearchResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinApplyRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinClassRequest;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinClassResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinPreviewResponse;
import cn.fish.cloud.classbuddy.webapp.clazz.entity.JoinRequestResponse;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生侧班级接口：我的班级、加入预览与加入。
 */
@RestController
@RequestMapping("/api/v1/classes")
@RequiredArgsConstructor
public class ClassController extends BaseController {

    private final ClazzCoreService clazzCoreService;

    /**
     * 当前学生已加入的班级列表。
     *
     * @return 班级列表
     */
    @GetMapping
    public ResponseResult<List<ClassResponse>> list() {
        return result(clazzCoreService.listForStudent(CurrentUser.id()).stream()
                .map(ClassConverter::toResponse)
                .toList());
    }

    /**
     * 当前学生已加入班级导入的课本列表。
     *
     * @param grade 年级筛选，可为空；非空时必须为 1~6
     * @return 课本文列表
     */
    @GetMapping("/textbooks")
    public ResponseResult<List<ClassTextbookResponse>> textbooks(
            @RequestParam(required = false) Integer grade) {
        return result(clazzCoreService.listClassTextbooksForStudent(CurrentUser.id(), grade).stream()
                .map(ClassConverter::toClassTextbookResponse)
                .toList());
    }

    /**
     * 按班级名称搜索可申请加入的班级。
     *
     * @param keyword 班级名称关键字
     * @return 搜索结果
     */
    @GetMapping("/search")
    public ResponseResult<List<ClassSearchResponse>> search(
            @RequestParam(required = false) String keyword) {
        return result(clazzCoreService.searchForStudent(CurrentUser.id(), keyword).stream()
                .map(ClassConverter::toSearchResponse)
                .toList());
    }

    /**
     * 当前学生待老师审批的入班申请。
     *
     * @return 待处理申请列表
     */
    @GetMapping("/join/requests")
    public ResponseResult<List<JoinRequestResponse>> pendingJoinRequests() {
        return result(clazzCoreService.listPendingJoinRequestsForStudent(CurrentUser.id()).stream()
                .map(ClassConverter::toJoinRequestResponse)
                .toList());
    }

    /**
     * 提交入班申请，等待老师审批。
     *
     * @param request 申请请求
     * @return 新建的待处理申请
     */
    @PostMapping("/join/apply")
    public ResponseResult<JoinRequestResponse> apply(@RequestBody(required = false) JoinApplyRequest request) {
        return result(ClassConverter.toJoinRequestResponse(clazzCoreService.applyJoin(CurrentUser.id(),
                ClassConverter.toApplyCommand(request))));
    }

    /**
     * 按邀请码预览班级与可认领占位姓名。
     *
     * @param inviteCode 邀请码
     * @return 预览结果
     */
    @GetMapping("/join/preview")
    public ResponseResult<JoinPreviewResponse> preview(
            @RequestParam(required = false) String inviteCode) {
        return result(ClassConverter.toPreviewResponse(clazzCoreService.previewJoin(inviteCode)));
    }

    /**
     * 凭邀请码加入班级或认领占位姓名。
     *
     * @param request 加入请求
     * @return 加入结果
     */
    @PostMapping("/join")
    public ResponseResult<JoinClassResponse> join(@RequestBody(required = false) JoinClassRequest request) {
        return result(ClassConverter.toJoinResponse(
                clazzCoreService.join(CurrentUser.id(), ClassConverter.toCommand(request))));
    }
}
