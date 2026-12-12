package cn.fish.cloud.classbuddy.webapp.homework.controller;

import cn.fish.cloud.classbuddy.core.homework.StudentHomeworkCoreService;
import cn.fish.cloud.classbuddy.core.homework.entity.SpeechEvaluationCommand;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.homework.converter.HomeworkConverter;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkAudioLinkResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkDetailResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSpeechResultRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSpeechResultResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSummaryResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkTaskResultsResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkTaskSubmitResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkWritingResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ListenProgressRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ListenProgressResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.WritingPhotoCompleteRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.WritingPhotoUploadRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.WritingPhotoUploadResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生作业接口：列表、详情、音频直链、听力、读/背评测与书写。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudentHomeworkController extends BaseController {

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
     * 作业快照音频的版本与签名直链；学生需可见，老师需为作业发布者。
     *
     * @param id         作业 id
     * @param snapshotId 快照 id
     * @return 音频版本与直链
     */
    @GetMapping("/homeworks/{id}/lessons/{snapshotId}/audio")
    public ResponseResult<HomeworkAudioLinkResponse> audio(@PathVariable Long id, @PathVariable Long snapshotId) {
        return result(HomeworkConverter.toAudioLinkResponse(
                studentHomeworkCoreService.audioLink(CurrentUser.id(), id, snapshotId)));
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
     * 上报读/背评测结果。
     *
     * @param id      作业 id
     * @param request 上报请求
     * @return 逐句结果与任务进度
     */
    @PostMapping("/homeworks/{id}/speech-results")
    public ResponseResult<HomeworkSpeechResultResponse> speechResult(
            @PathVariable Long id, @RequestBody(required = false) HomeworkSpeechResultRequest request) {
        SpeechEvaluationCommand command = new SpeechEvaluationCommand(
                request == null ? null : request.getTaskType(),
                request == null ? null : request.getLessonSnapshotId(),
                request == null ? null : request.getSeq(),
                request == null || request.getResult() == null ? null : request.getResult().toString());
        return result(HomeworkConverter.toSpeechResultResponse(
                studentHomeworkCoreService.evaluate(CurrentUser.id(), id, command)));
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
     * 申请书写照片的上传登记凭证与直传地址。
     *
     * @param id      作业 id
     * @param request 上传登记请求
     * @return 凭证与直传地址
     */
    @PostMapping("/homeworks/{id}/writing/photo-uploads")
    public ResponseResult<WritingPhotoUploadResponse> requestPhotoUpload(
            @PathVariable Long id, @RequestBody(required = false) WritingPhotoUploadRequest request) {
        Long size = request == null ? null : request.getSize();
        return result(HomeworkConverter.toUploadGrantResponse(studentHomeworkCoreService.requestWritingPhotoUpload(
                CurrentUser.id(), id, request == null ? null : request.getFileName(),
                request == null ? null : request.getContentType(), size == null ? 0L : size)));
    }

    /**
     * 登记直传的书写照片。
     *
     * @param id      作业 id
     * @param request 登记请求
     * @return 书写任务
     */
    @PostMapping("/homeworks/{id}/writing/photos")
    public ResponseResult<HomeworkWritingResponse> completePhotoUpload(
            @PathVariable Long id, @RequestBody(required = false) WritingPhotoCompleteRequest request) {
        return result(HomeworkConverter.toWritingResponse(studentHomeworkCoreService.completeWritingPhotoUpload(
                CurrentUser.id(), id, request == null ? null : request.getUploadToken())));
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
}
