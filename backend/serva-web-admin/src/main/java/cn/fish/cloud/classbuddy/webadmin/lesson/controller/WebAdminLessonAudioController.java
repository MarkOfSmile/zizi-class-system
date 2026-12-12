package cn.fish.cloud.classbuddy.webadmin.lesson.controller;

import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.lesson.LessonAudioCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioUploadDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webadmin.common.WebAdminGuard;
import cn.fish.cloud.classbuddy.webadmin.lesson.converter.WebAdminLessonConverter;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminAudioCompleteRequest;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminAudioLinkResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminAudioUploadGrantResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminAudioUploadRequest;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonAudioResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminTimingSaveRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Web 管理端示范音频直传登记、时间轴与直链接口。
 */
@RestController
@RequestMapping("/api/v1/web-admin/lessons")
@RequiredArgsConstructor
public class WebAdminLessonAudioController extends BaseController {

    /** 管理端固定账号没有用户表 id，上传凭证的签发人固定为 0，申请与登记两步保持一致 */
    private static final long UPLOAD_ISSUER = 0L;

    private final LessonAudioCoreService lessonAudioCoreService;

    private final WebAdminGuard webAdminGuard;

    /**
     * 申请示范音频的上传登记：校验格式与大小，返回凭证与预签名直传地址。
     *
     * @param id      课文 id
     * @param request 文件名、内容类型与大小；大小为空按 0 处理
     * @return 上传登记凭证与直传地址
     */
    @PostMapping("/{id}/audio/uploads")
    public ResponseResult<WebAdminAudioUploadGrantResponse> requestUpload(
            @PathVariable Long id,
            @RequestBody(required = false) WebAdminAudioUploadRequest request) {
        webAdminGuard.requireAdmin();
        UploadGrantDTO grant = lessonAudioCoreService.requestUpload(id,
                request == null ? null : request.getFileName(),
                request == null ? null : request.getContentType(),
                request == null || request.getSize() == null ? 0L : request.getSize(),
                UPLOAD_ISSUER);
        return result(WebAdminLessonConverter.toUploadGrantResponse(grant));
    }

    /**
     * 登记直传的示范音频：核对并转正后转码定位，返回课文详情与兜底估算句数。
     *
     * @param id      课文 id
     * @param request 上传登记凭证
     * @return 课文详情 + 兜底估算句数
     */
    @PostMapping("/{id}/audio/complete")
    public ResponseResult<WebAdminLessonAudioResponse> complete(
            @PathVariable Long id,
            @RequestBody(required = false) WebAdminAudioCompleteRequest request) {
        webAdminGuard.requireAdmin();
        AudioUploadDTO result = lessonAudioCoreService.completeUpload(id,
                request == null ? null : request.getUploadToken(), UPLOAD_ISSUER);
        return result(WebAdminLessonConverter.toAudioResponse(result));
    }

    /**
     * 保存每句起止时间。
     *
     * @param id      课文 id
     * @param request 时间轴
     * @return 保存后的课文详情
     */
    @PutMapping("/{id}/audio/timings")
    public ResponseResult<WebAdminLessonDetailResponse> saveTimings(
            @PathVariable Long id,
            @RequestBody(required = false) WebAdminTimingSaveRequest request) {
        webAdminGuard.requireAdmin();
        AdminLessonDTO lesson = lessonAudioCoreService.saveTimings(id,
                WebAdminLessonConverter.toTimingInputs(request));
        return result(WebAdminLessonConverter.toDetailResponse(lesson));
    }

    /**
     * 查询示范音频的版本与读取直链；音频未就绪时返回 15012。
     *
     * @param id 课文 id
     * @return 音频版本、直链与元数据
     */
    @GetMapping("/{id}/audio")
    public ResponseResult<WebAdminAudioLinkResponse> audio(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        return result(WebAdminLessonConverter.toAudioLinkResponse(lessonAudioCoreService.audioLink(id)));
    }
}
