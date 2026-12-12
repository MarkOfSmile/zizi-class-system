package cn.fish.cloud.classbuddy.webadmin.lesson.controller;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import cn.fish.cloud.classbuddy.core.lesson.LessonAudioCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioStreamDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioUploadDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.web.support.StreamResponseSupport;
import cn.fish.cloud.classbuddy.webadmin.common.WebAdminGuard;
import cn.fish.cloud.classbuddy.webadmin.lesson.converter.WebAdminLessonConverter;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonAudioResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminTimingSaveRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Web 管理端示范音频上传、时间轴与音频流接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/web-admin/lessons")
@RequiredArgsConstructor
public class WebAdminLessonAudioController extends BaseController {

    private static final String TEMP_PREFIX = "web-admin-lesson-audio-";

    private static final String TEMP_DEFAULT_SUFFIX = ".tmp";

    private final LessonAudioCoreService lessonAudioCoreService;

    private final WebAdminGuard webAdminGuard;

    /**
     * 上传示范音频：落临时文件后交由 core 转码与定位，finally 删除临时文件。
     *
     * @param id    课文 id
     * @param audio 上传音频
     * @return 课文详情 + 兜底估算句数
     */
    @PostMapping(value = "/{id}/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseResult<WebAdminLessonAudioResponse> upload(@PathVariable Long id,
                                                              @RequestPart("audio") MultipartFile audio) {
        webAdminGuard.requireAdmin();
        if (audio == null || audio.isEmpty()) {
            throw TextbookErrorCode.AUDIO_FORMAT_NOT_SUPPORTED.toException();
        }
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(TEMP_PREFIX, suffixOf(audio.getOriginalFilename()));
            try (InputStream inputStream = audio.getInputStream()) {
                Files.copy(inputStream, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            AudioUploadDTO result = lessonAudioCoreService.upload(id, tempFile, audio.getOriginalFilename(),
                    audio.getContentType(), audio.getSize());
            return result(WebAdminLessonConverter.toAudioResponse(result));
        }
        catch (IOException e) {
            throw new BusinessException(TextbookErrorCode.AUDIO_PROCESS_FAILED.getCode(),
                    TextbookErrorCode.AUDIO_PROCESS_FAILED.getMessage(), e);
        }
        finally {
            deleteTempFile(tempFile);
        }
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
     * 读取示范音频；无 Range 返回 200，合法 Range 返回 206，非法 Range 返回 416。
     *
     * @param id          课文 id
     * @param rangeHeader Range 请求头，可为空
     * @param response    原始响应
     * @throws IOException 写流失败
     */
    @GetMapping("/{id}/audio")
    public void audio(@PathVariable Long id,
                      @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader,
                      HttpServletResponse response) throws IOException {
        webAdminGuard.requireAdmin();
        AudioStreamDTO stream = lessonAudioCoreService.openStream(id);
        try (InputStream input = stream.inputStream()) {
            StreamResponseSupport.writeRange(input, stream.length(), stream.contentType(), rangeHeader, response);
        }
    }

    /**
     * 取原文件扩展名作为临时文件后缀；无扩展名或含非法字符时使用 .tmp。
     */
    private static String suffixOf(String fileName) {
        if (fileName == null) {
            return TEMP_DEFAULT_SUFFIX;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return TEMP_DEFAULT_SUFFIX;
        }
        String suffix = fileName.substring(dot).replaceAll("[^A-Za-z0-9.]", "");
        return suffix.length() <= 1 ? TEMP_DEFAULT_SUFFIX : suffix;
    }

    private static void deleteTempFile(Path tempFile) {
        if (tempFile == null) {
            return;
        }
        try {
            Files.deleteIfExists(tempFile);
        }
        catch (IOException e) {
            log.warn("删除音频上传临时文件失败，file={}", tempFile, e);
        }
    }
}
