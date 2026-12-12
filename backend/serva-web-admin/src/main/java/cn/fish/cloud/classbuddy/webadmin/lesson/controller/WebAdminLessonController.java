package cn.fish.cloud.classbuddy.webadmin.lesson.controller;

import cn.fish.cloud.classbuddy.core.lesson.LessonCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webadmin.common.WebAdminGuard;
import cn.fish.cloud.classbuddy.webadmin.lesson.converter.WebAdminLessonConverter;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonSaveRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Web 管理端课文维护接口。
 */
@RestController
@RequestMapping("/api/v1/web-admin")
@RequiredArgsConstructor
public class WebAdminLessonController extends BaseController {

    private final LessonCoreService lessonCoreService;

    private final WebAdminGuard webAdminGuard;

    /**
     * 在课本下新建课文。
     *
     * @param textbookId 课本 id
     * @param request    课文内容
     * @return 新建后的课文详情
     */
    @PostMapping("/textbooks/{textbookId}/lessons")
    public ResponseResult<WebAdminLessonDetailResponse> create(
            @PathVariable Long textbookId,
            @RequestBody(required = false) WebAdminLessonSaveRequest request) {
        webAdminGuard.requireAdmin();
        return result(WebAdminLessonConverter.toDetailResponse(
                lessonCoreService.create(textbookId, WebAdminLessonConverter.toCommand(request))));
    }

    /**
     * 查询课文详情。
     *
     * @param id 课文 id
     * @return 课文详情
     */
    @GetMapping("/lessons/{id}")
    public ResponseResult<WebAdminLessonDetailResponse> detail(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        return result(WebAdminLessonConverter.toDetailResponse(lessonCoreService.detailForAdmin(id)));
    }

    /**
     * 修改课文与句子。
     *
     * @param id      课文 id
     * @param request 课文内容
     * @return 修改后的课文详情
     */
    @PutMapping("/lessons/{id}")
    public ResponseResult<WebAdminLessonDetailResponse> update(
            @PathVariable Long id,
            @RequestBody(required = false) WebAdminLessonSaveRequest request) {
        webAdminGuard.requireAdmin();
        return result(WebAdminLessonConverter.toDetailResponse(
                lessonCoreService.update(id, WebAdminLessonConverter.toCommand(request))));
    }

    /**
     * 删除课文与句子。
     *
     * @param id 课文 id
     * @return 空响应
     */
    @DeleteMapping("/lessons/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        lessonCoreService.remove(id);
        return result();
    }
}
