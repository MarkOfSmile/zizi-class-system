package cn.fish.cloud.classbuddy.webadmin.clazz.controller;

import cn.fish.cloud.classbuddy.core.operations.OperationsCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webadmin.clazz.converter.WebAdminClassConverter;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassNameRequest;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassResponse;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassTextbookImportRequest;
import cn.fish.cloud.classbuddy.webadmin.clazz.entity.WebAdminClassTextbookResponse;
import cn.fish.cloud.classbuddy.webadmin.common.WebAdminGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Web 管理端班级管理接口。
 */
@RestController
@RequestMapping("/api/v1/web-admin/classes")
@RequiredArgsConstructor
public class WebAdminClassController extends BaseController {

    private final OperationsCoreService operationsCoreService;

    private final WebAdminGuard webAdminGuard;

    /**
     * 全部班级分页列表。
     *
     * @param keyword  班级名/老师手机号/老师昵称模糊关键字
     * @param pageNum  页码
     * @param pageSize 每页记录数
     * @return 班级分页
     */
    @GetMapping
    public ResponseResult<List<WebAdminClassResponse>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") long pageSize) {
        webAdminGuard.requireAdmin();
        return resultPage(operationsCoreService.listClasses(keyword, pageNum, pageSize)
                .map(WebAdminClassConverter::toResponse));
    }

    /**
     * 班级详情与成员列表。
     *
     * @param id 班级 id
     * @return 班级详情
     */
    @GetMapping("/{id}")
    public ResponseResult<WebAdminClassDetailResponse> detail(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        return result(WebAdminClassConverter.toDetailResponse(operationsCoreService.classDetail(id)));
    }

    /**
     * 修改班级名称。
     *
     * @param id      班级 id
     * @param request 新名称
     * @return 更新后的班级
     */
    @PutMapping("/{id}")
    public ResponseResult<WebAdminClassResponse> rename(@PathVariable Long id,
                                                        @RequestBody(required = false) WebAdminClassNameRequest request) {
        webAdminGuard.requireAdmin();
        return result(WebAdminClassConverter.toResponse(
                operationsCoreService.renameClass(id, request == null ? null : request.getName())));
    }

    /**
     * 重新生成邀请码，旧码立即失效。
     *
     * @param id 班级 id
     * @return 更新后的班级
     */
    @PostMapping("/{id}/invite-code")
    public ResponseResult<WebAdminClassResponse> regenerateInviteCode(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        return result(WebAdminClassConverter.toResponse(operationsCoreService.regenerateInviteCode(id)));
    }

    /**
     * 选择课本导入班级；已导入的课本跳过。
     *
     * @param id      班级 id
     * @param request 课本 id 列表
     * @return 导入后的班级课本文列表
     */
    @PostMapping("/{id}/textbooks")
    public ResponseResult<List<WebAdminClassTextbookResponse>> importTextbooks(
            @PathVariable Long id,
            @RequestBody(required = false) WebAdminClassTextbookImportRequest request) {
        webAdminGuard.requireAdmin();
        return result(operationsCoreService.importClassTextbooks(id,
                        request == null ? null : request.getTextbookIds()).stream()
                .map(WebAdminClassConverter::toTextbookResponse)
                .toList());
    }

    /**
     * 从班级移除已导入的课本。
     *
     * @param id         班级 id
     * @param textbookId 课本 id
     * @return 空响应
     */
    @DeleteMapping("/{id}/textbooks/{textbookId}")
    public ResponseResult<Void> removeTextbook(@PathVariable Long id, @PathVariable Long textbookId) {
        webAdminGuard.requireAdmin();
        operationsCoreService.removeClassTextbook(id, textbookId);
        return result();
    }

    /**
     * 删除班级。
     *
     * @param id 班级 id
     * @return 空响应
     */
    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        operationsCoreService.deleteClass(id);
        return result();
    }
}
