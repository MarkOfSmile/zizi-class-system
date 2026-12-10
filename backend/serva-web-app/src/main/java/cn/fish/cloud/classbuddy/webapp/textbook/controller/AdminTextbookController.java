package cn.fish.cloud.classbuddy.webapp.textbook.controller;

import cn.fish.cloud.classbuddy.core.textbook.TextbookCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.AdminGuard;
import cn.fish.cloud.classbuddy.webapp.textbook.converter.TextbookConverter;
import cn.fish.cloud.classbuddy.webapp.textbook.entity.TextbookDetailResponse;
import cn.fish.cloud.classbuddy.webapp.textbook.entity.TextbookResponse;
import cn.fish.cloud.classbuddy.webapp.textbook.entity.TextbookSaveRequest;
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
 * 管理端课本维护接口。
 */
@RestController
@RequestMapping("/api/v1/admin/textbooks")
@RequiredArgsConstructor
public class AdminTextbookController extends BaseController {

    private final TextbookCoreService textbookCoreService;

    private final AdminGuard adminGuard;

    /**
     * 查询全部课本。
     *
     * @return 课本列表
     */
    @GetMapping
    public ResponseResult<List<TextbookResponse>> list() {
        adminGuard.requireAdmin();
        return result(textbookCoreService.adminList().stream()
                .map(TextbookConverter::toResponse)
                .toList());
    }

    /**
     * 新建课本。
     *
     * @param request 年级与册次
     * @return 新建后的课本
     */
    @PostMapping
    public ResponseResult<TextbookResponse> create(@RequestBody(required = false) TextbookSaveRequest request) {
        adminGuard.requireAdmin();
        TextbookSaveRequest body = request == null ? new TextbookSaveRequest() : request;
        return result(TextbookConverter.toResponse(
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
    public ResponseResult<TextbookResponse> update(@PathVariable Long id,
                                                   @RequestBody(required = false) TextbookSaveRequest request) {
        adminGuard.requireAdmin();
        TextbookSaveRequest body = request == null ? new TextbookSaveRequest() : request;
        return result(TextbookConverter.toResponse(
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
        adminGuard.requireAdmin();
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
    public ResponseResult<TextbookDetailResponse> detail(@PathVariable Long id) {
        adminGuard.requireAdmin();
        return result(TextbookConverter.toDetailResponse(textbookCoreService.detail(id)));
    }
}
