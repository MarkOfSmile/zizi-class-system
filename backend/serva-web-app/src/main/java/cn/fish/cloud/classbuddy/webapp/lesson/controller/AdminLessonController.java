package cn.fish.cloud.classbuddy.webapp.lesson.controller;

import cn.fish.cloud.classbuddy.core.lesson.LessonCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.AdminGuard;
import cn.fish.cloud.classbuddy.webapp.lesson.converter.LessonConverter;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.AdminLessonResponse;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.LessonSaveRequest;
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
 * 管理端课文维护接口。
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminLessonController extends BaseController {

    private final LessonCoreService lessonCoreService;

    private final AdminGuard adminGuard;

    /**
     * 在课本下新建课文。
     *
     * @param textbookId 课本 id
     * @param request    课文内容
     * @return 新建后的管理端课文详情
     */
    @PostMapping("/textbooks/{textbookId}/lessons")
    public ResponseResult<AdminLessonResponse> create(@PathVariable Long textbookId,
                                                      @RequestBody(required = false) LessonSaveRequest request) {
        adminGuard.requireAdmin();
        return result(LessonConverter.toAdminResponse(
                lessonCoreService.create(textbookId, LessonConverter.toCommand(request))));
    }

    /**
     * 查询管理端课文详情。
     *
     * @param id 课文 id
     * @return 管理端课文详情
     */
    @GetMapping("/lessons/{id}")
    public ResponseResult<AdminLessonResponse> detail(@PathVariable Long id) {
        adminGuard.requireAdmin();
        return result(LessonConverter.toAdminResponse(lessonCoreService.detailForAdmin(id)));
    }

    /**
     * 修改课文与句子。
     *
     * @param id      课文 id
     * @param request 课文内容
     * @return 修改后的管理端课文详情
     */
    @PutMapping("/lessons/{id}")
    public ResponseResult<AdminLessonResponse> update(@PathVariable Long id,
                                                      @RequestBody(required = false) LessonSaveRequest request) {
        adminGuard.requireAdmin();
        return result(LessonConverter.toAdminResponse(
                lessonCoreService.update(id, LessonConverter.toCommand(request))));
    }

    /**
     * 删除课文与句子。
     *
     * @param id 课文 id
     * @return 空响应
     */
    @DeleteMapping("/lessons/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        adminGuard.requireAdmin();
        lessonCoreService.remove(id);
        return result();
    }
}
