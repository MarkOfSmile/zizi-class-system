package cn.fish.cloud.classbuddy.webapp.homework.controller;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.HomeworkErrorCode;
import cn.fish.cloud.classbuddy.core.homework.StudentHomeworkCoreService;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkFileStreamDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SpeechEvaluationCommand;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.StreamResponseSupport;
import cn.fish.cloud.classbuddy.webapp.homework.converter.HomeworkConverter;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkDetailResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSpeechResultResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSummaryResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkTaskResultsResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkTaskSubmitResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkWritingResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ListenProgressRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ListenProgressResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * 学生作业接口：列表、详情、音频、听力、读/背评测与书写。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudentHomeworkController extends BaseController {

    private static final String TEMP_PREFIX = "homework-upload-";

    private static final String TEMP_DEFAULT_SUFFIX = ".tmp";

    private final StudentHomeworkCoreService studentHomeworkCoreService;

    /**
     * 班级作业分页。
     *
     * @param classId  班级 id
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 作业摘要分页
     */
    @GetMapping("/classes/{classId}/homeworks")
    public ResponseResult<List<HomeworkSummaryResponse>> list(@PathVariable Long classId,
                                                              @RequestParam(defaultValue = "1") long pageNum,
                                                              @RequestParam(defaultValue = "20") long pageSize) {
        return resultPage(studentHomeworkCoreService.listByClass(CurrentUser.id(), classId, pageNum, pageSize)
                .map(HomeworkConverter::toSummaryResponse));
    }

    /**
     * 作业详情。
     *
     * @param id 作业 id
     * @return 作业详情
     */
    @GetMapping("/homeworks/{id}")
    public ResponseResult<HomeworkDetailResponse> detail(@PathVariable Long id) {
        return result(HomeworkConverter.toDetailResponse(studentHomeworkCoreService.detail(CurrentUser.id(), id)));
    }

    /**
     * 作业快照音频流，支持 Range。
     *
     * @param id        作业 id
     * @param snapshotId 快照 id
     * @param rangeHeader Range 请求头
     * @param response  原始响应
     * @throws IOException 写流失败
     */
    @GetMapping("/homeworks/{id}/lessons/{snapshotId}/audio")
    public void audio(@PathVariable Long id,
                      @PathVariable Long snapshotId,
                      @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader,
                      HttpServletResponse response) throws IOException {
        HomeworkFileStreamDTO stream = studentHomeworkCoreService.openAudio(CurrentUser.id(), id, snapshotId);
        try (InputStream input = stream.inputStream()) {
            StreamResponseSupport.writeRange(input, stream.length(), stream.contentType(), rangeHeader, response);
        }
    }

    /**
     * 上报听力进度。
     *
     * @param id      作业 id
     * @param request 进度请求
     * @return 进度与任务状态
     */
    @PostMapping("/homeworks/{id}/listen-progress")
    public ResponseResult<ListenProgressResponse> listenProgress(
            @PathVariable Long id, @RequestBody(required = false) ListenProgressRequest request) {
        return result(HomeworkConverter.toListenProgressResponse(studentHomeworkCoreService.saveListenProgress(
                CurrentUser.id(), id, request == null ? null : request.getLessonSnapshotId(),
                request == null ? null : request.getPositionMs())));
    }

    /**
     * 作业读/背单句评测。
     *
     * @param id            作业 id
     * @param taskType      任务类型：2 读，3 背
     * @param snapshotId    快照 id
     * @param seq           句序
     * @param referenceText 参考文本（可空）
     * @param audio         录音
     * @return 逐词结果与任务进度
     */
    @PostMapping(value = "/homeworks/{id}/speech-evaluations", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseResult<HomeworkSpeechResultResponse> evaluate(
            @PathVariable Long id,
            @RequestParam(required = false) Integer taskType,
            @RequestParam(required = false) Long lessonSnapshotId,
            @RequestParam(required = false) Integer seq,
            @RequestParam(required = false) String referenceText,
            @RequestPart(value = "audio", required = false) MultipartFile audio) {
        if (audio == null || audio.isEmpty()) {
            throw HomeworkErrorCode.EVAL_PARAM_INVALID.toException();
        }
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(TEMP_PREFIX, suffixOf(audio.getOriginalFilename()));
            try (InputStream input = audio.getInputStream()) {
                Files.copy(input, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            SpeechEvaluationCommand command = new SpeechEvaluationCommand(taskType, lessonSnapshotId, seq,
                    referenceText, tempFile, audio.getOriginalFilename(), audio.getContentType(), audio.getSize());
            return result(HomeworkConverter.toSpeechResultResponse(
                    studentHomeworkCoreService.evaluate(CurrentUser.id(), id, command)));
        }
        catch (IOException e) {
            throw new BusinessException(HomeworkErrorCode.EVAL_PARAM_INVALID.getCode(),
                    HomeworkErrorCode.EVAL_PARAM_INVALID.getMessage(), e);
        }
        finally {
            deleteTempFile(tempFile);
        }
    }

    /**
     * 提交读/背任务。
     *
     * @param id       作业 id
     * @param taskType 任务类型
     * @return 提交后的任务状态
     */
    @PostMapping("/homeworks/{id}/tasks/{taskType}/submit")
    public ResponseResult<HomeworkTaskSubmitResponse> submit(@PathVariable Long id,
                                                             @PathVariable Integer taskType) {
        return result(HomeworkConverter.toTaskSubmitResponse(
                studentHomeworkCoreService.submitTask(CurrentUser.id(), id, taskType)));
    }

    /**
     * 读/背任务逐句结果。
     *
     * @param id       作业 id
     * @param taskType 任务类型
     * @return 逐句结果
     */
    @GetMapping("/homeworks/{id}/tasks/{taskType}/results")
    public ResponseResult<HomeworkTaskResultsResponse> taskResults(@PathVariable Long id,
                                                                   @PathVariable Integer taskType) {
        return result(HomeworkConverter.toTaskResultsResponse(
                studentHomeworkCoreService.taskResults(CurrentUser.id(), id, taskType)));
    }

    /**
     * 书写任务状态与照片。
     *
     * @param id 作业 id
     * @return 书写任务
     */
    @GetMapping("/homeworks/{id}/writing")
    public ResponseResult<HomeworkWritingResponse> writing(@PathVariable Long id) {
        return result(HomeworkConverter.toWritingResponse(
                studentHomeworkCoreService.writing(CurrentUser.id(), id)));
    }

    /**
     * 上传书写照片。
     *
     * @param id    作业 id
     * @param photo 照片
     * @return 书写任务
     */
    @PostMapping(value = "/homeworks/{id}/writing/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseResult<HomeworkWritingResponse> uploadPhoto(@PathVariable Long id,
                                                               @RequestPart(value = "photo", required = false)
                                                               MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            throw HomeworkErrorCode.WRITING_PHOTO_INVALID.toException();
        }
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(TEMP_PREFIX, suffixOf(photo.getOriginalFilename()));
            try (InputStream input = photo.getInputStream()) {
                Files.copy(input, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return result(HomeworkConverter.toWritingResponse(studentHomeworkCoreService.uploadWritingPhoto(
                    CurrentUser.id(), id, tempFile, photo.getOriginalFilename(), photo.getContentType(),
                    photo.getSize())));
        }
        catch (IOException e) {
            throw new BusinessException(HomeworkErrorCode.WRITING_PHOTO_INVALID.getCode(),
                    HomeworkErrorCode.WRITING_PHOTO_INVALID.getMessage(), e);
        }
        finally {
            deleteTempFile(tempFile);
        }
    }

    /**
     * 删除书写照片。
     *
     * @param id      作业 id
     * @param photoId 照片 id
     * @return 书写任务
     */
    @DeleteMapping("/homeworks/{id}/writing/photos/{photoId}")
    public ResponseResult<HomeworkWritingResponse> deletePhoto(@PathVariable Long id,
                                                               @PathVariable Long photoId) {
        return result(HomeworkConverter.toWritingResponse(studentHomeworkCoreService.deleteWritingPhoto(
                CurrentUser.id(), id, photoId)));
    }

    /**
     * 提交书写作业。
     *
     * @param id 作业 id
     * @return 书写任务
     */
    @PostMapping("/homeworks/{id}/writing/submit")
    public ResponseResult<HomeworkWritingResponse> submitWriting(@PathVariable Long id) {
        return result(HomeworkConverter.toWritingResponse(
                studentHomeworkCoreService.submitWriting(CurrentUser.id(), id)));
    }

    /**
     * 学生查看自己的书写照片。
     *
     * @param id      作业 id
     * @param photoId 照片 id
     * @param response 原始响应
     * @throws IOException 写流失败
     */
    @GetMapping("/homeworks/{id}/writing/photos/{photoId}")
    public void photo(@PathVariable Long id, @PathVariable Long photoId, HttpServletResponse response)
            throws IOException {
        HomeworkFileStreamDTO stream = studentHomeworkCoreService.openWritingPhoto(CurrentUser.id(), id, photoId);
        try (InputStream input = stream.inputStream()) {
            StreamResponseSupport.writeFile(input, stream.length(), stream.contentType(), response);
        }
    }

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
            log.warn("删除作业上传临时文件失败，file={}", tempFile, e);
        }
    }
}
