package cn.fish.cloud.classbuddy.webadmin.textbook.controller;

import cn.fish.cloud.classbuddy.core.textbook.TextbookCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webadmin.common.WebAdminGuard;
import cn.fish.cloud.classbuddy.webadmin.textbook.converter.WebAdminTextbookConverter;
import cn.fish.cloud.classbuddy.webadmin.textbook.entity.WebAdminTextbookDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.textbook.entity.WebAdminTextbookResponse;
import cn.fish.cloud.classbuddy.webadmin.textbook.entity.WebAdminTextbookSaveRequest;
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
 * Web 管理端课本维护接口。
 */
@RestController
@RequestMapping("/api/v1/web-admin/textbooks")
@RequiredArgsConstructor
public class WebAdminTextbookController extends BaseController {

    private final TextbookCoreService textbookCoreService;

    private final WebAdminGuard webAdminGuard;

    /**
     * 查询全部课本。
     *
     * @return 课本列表
     */
    @GetMapping
    public ResponseResult<List<WebAdminTextbookResponse>> list() {
        webAdminGuard.requireAdmin();
        return result(textbookCoreService.adminList().stream()
                .map(WebAdminTextbookConverter::toResponse)
                .toList());
    }

    /**
     * 新建课本。
     *
     * @param request 年级与册次
     * @return 新建后的课本
     */
    @PostMapping
    public ResponseResult<WebAdminTextbookResponse> create(
            @RequestBody(required = false) WebAdminTextbookSaveRequest request) {
        webAdminGuard.requireAdmin();
        WebAdminTextbookSaveRequest body = request == null ? new WebAdminTextbookSaveRequest() : request;
        return result(WebAdminTextbookConverter.toResponse(
                textbookCoreService.create(body.getGrade(), body.getSemester())));
    }

    /**
     * 修改课本年级与册次。
     *
     * @param id      课本 id
     * @param request 年级与册次
     * @return 修改后的课本
     */
    @PutMapping("/{id}")
    public ResponseResult<WebAdminTextbookResponse> update(
            @PathVariable Long id,
            @RequestBody(required = false) WebAdminTextbookSaveRequest request) {
        webAdminGuard.requireAdmin();
        WebAdminTextbookSaveRequest body = request == null ? new WebAdminTextbookSaveRequest() : request;
        return result(WebAdminTextbookConverter.toResponse(
                textbookCoreService.update(id, body.getGrade(), body.getSemester())));
    }

    /**
     * 删除课本及其课文、句子。
     *
     * @param id 课本 id
     * @return 空响应
     */
    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        textbookCoreService.remove(id);
        return result();
    }

    /**
     * 查询课本详情与课文摘要列表。
     *
     * @param id 课本 id
     * @return 课本详情
     */
    @GetMapping("/{id}")
    public ResponseResult<WebAdminTextbookDetailResponse> detail(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        return result(WebAdminTextbookConverter.toDetailResponse(textbookCoreService.detail(id)));
    }
}
