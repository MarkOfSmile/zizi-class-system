package cn.fish.cloud.classbuddy.webapp.lesson.controller;

import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.lesson.LessonAudioCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioUploadDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.AdminGuard;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.lesson.converter.LessonConverter;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.AdminLessonAudioResponse;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.AdminLessonResponse;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.AudioCompleteRequest;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.AudioUploadGrantResponse;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.AudioUploadRequest;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.TimingSaveRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端示范音频直传登记与时间轴接口。
 */
@RestController
@RequestMapping("/api/v1/admin/lessons")
@RequiredArgsConstructor
public class AdminLessonAudioController extends BaseController {

    private final LessonAudioCoreService lessonAudioCoreService;

    private final AdminGuard adminGuard;

    /**
     * 申请示范音频的上传登记：校验格式与大小，返回凭证与预签名直传地址。
     *
     * @param id      课文 id
     * @param request 文件名、内容类型与大小；大小为空按 0 处理
     * @return 上传登记凭证与直传地址
     */
    @PostMapping("/{id}/audio/uploads")
    public ResponseResult<AudioUploadGrantResponse> requestUpload(
            @PathVariable Long id,
            @RequestBody(required = false) AudioUploadRequest request) {
        adminGuard.requireAdmin();
        UploadGrantDTO grant = lessonAudioCoreService.requestUpload(id,
                request == null ? null : request.getFileName(),
                request == null ? null : request.getContentType(),
                request == null || request.getSize() == null ? 0L : request.getSize(),
                CurrentUser.id());
        return result(LessonConverter.toUploadGrantResponse(grant));
    }

    /**
     * 登记直传的示范音频：核对并转正后转码定位，返回课文详情与兜底估算句数。
     *
     * @param id      课文 id
     * @param request 上传登记凭证
     * @return 管理端课文详情 + 兜底估算句数
     */
    @PostMapping("/{id}/audio/complete")
    public ResponseResult<AdminLessonAudioResponse> complete(
            @PathVariable Long id,
            @RequestBody(required = false) AudioCompleteRequest request) {
        adminGuard.requireAdmin();
        AudioUploadDTO result = lessonAudioCoreService.completeUpload(id,
                request == null ? null : request.getUploadToken(), CurrentUser.id());
        return result(LessonConverter.toAudioResponse(result));
    }

    /**
     * 保存每句起止时间。
     *
     * @param id      课文 id
     * @param request 时间轴
     * @return 保存后的管理端课文详情
     */
    @PutMapping("/{id}/audio/timings")
    public ResponseResult<AdminLessonResponse> saveTimings(@PathVariable Long id,
                                                           @RequestBody(required = false) TimingSaveRequest request) {
        adminGuard.requireAdmin();
        AdminLessonDTO lesson = lessonAudioCoreService.saveTimings(id, LessonConverter.toTimingInputs(request));
        return result(LessonConverter.toAdminResponse(lesson));
    }
}
