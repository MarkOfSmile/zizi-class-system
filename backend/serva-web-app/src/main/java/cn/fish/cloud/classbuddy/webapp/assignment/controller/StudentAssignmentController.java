package cn.fish.cloud.classbuddy.webapp.assignment.controller;

import cn.fish.cloud.classbuddy.core.assignment.StudentAssignmentCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentDetailDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentRecordingResultDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionRecordingsDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.AssignmentRecordingRequest;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.OtherFileCompleteRequest;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.OtherSubmitRequest;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.OtherUploadRequest;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生作业接口：作业详情、整段读/背评测与其它作业。
 *
 * <p>出参直接复用 core DTO，保持与 APP 契约一致，不再维护同构 Response。</p>
 */
@RestController
@RequestMapping("/api/v1/homeworks")
@RequiredArgsConstructor
public class StudentAssignmentController extends BaseController {

    private final StudentAssignmentCoreService studentAssignmentCoreService;

    /**
     * 作业详情：页/块快照、读/背开关、分数线与其它说明。
     *
     * @param id 作业 id
     * @return 作业详情
     */
    @GetMapping("/{id}")
    public ResponseResult<AssignmentDetailDTO> detail(@PathVariable Long id) {
        return result(studentAssignmentCoreService.detail(CurrentUser.id(), id));
    }

    /**
     * 提交一次整段读/背评测结果。
     *
     * @param id      作业 id
     * @param sectionId 板块快照 id
     * @param request 模式与 SDK 原始结果
     * @return 本次录音与板块进度
     */
    @PostMapping("/{id}/sections/{sectionId}/recordings")
    public ResponseResult<AssignmentRecordingResultDTO> submitRecording(
            @PathVariable Long id, @PathVariable Long sectionId,
            @RequestBody(required = false) AssignmentRecordingRequest request) {
        AssignmentRecordingRequest body = request == null ? new AssignmentRecordingRequest() : request;
        return result(studentAssignmentCoreService.submitRecording(CurrentUser.id(), id, sectionId,
                body.getMode(), body.getResult() == null ? null : body.getResult().toString()));
    }

    /**
     * 本人在某板块的读/背录音与完整报告。
     *
     * @param id        作业 id
     * @param sectionId 板块快照 id
     * @param mode      模式：1 读，2 背；为空时优先读、其次背
     * @return 录音列表与板块进度
     */
    @GetMapping("/{id}/sections/{sectionId}/recordings")
    public ResponseResult<AssignmentSectionRecordingsDTO> sectionRecordings(
            @PathVariable Long id, @PathVariable Long sectionId,
            @RequestParam(required = false) Integer mode) {
        return result(studentAssignmentCoreService.sectionRecordings(CurrentUser.id(), id, sectionId, mode));
    }

    /**
     * 其它作业状态、附件与提交信息。
     *
     * @param id 作业 id
     * @return 其它作业
     */
    @GetMapping("/{id}/other")
    public ResponseResult<AssignmentOtherDTO> other(@PathVariable Long id) {
        return result(studentAssignmentCoreService.other(CurrentUser.id(), id));
    }

    /**
     * 申请其它作业附件直传凭证。
     *
     * @param id      作业 id
     * @param request 文件元数据
     * @return 上传登记凭证与直传地址
     */
    @PostMapping("/{id}/other/uploads")
    public ResponseResult<UploadGrantDTO> requestOtherUpload(
            @PathVariable Long id, @RequestBody(required = false) OtherUploadRequest request) {
        OtherUploadRequest body = request == null ? new OtherUploadRequest() : request;
        return result(studentAssignmentCoreService.requestOtherUpload(CurrentUser.id(), id, body.getFileName(),
                body.getContentType(), body.getSize()));
    }

    /**
     * 登记直传完成的其它作业附件。
     *
     * @param id      作业 id
     * @param request 上传登记凭证
     * @return 其它作业
     */
    @PostMapping("/{id}/other/files")
    public ResponseResult<AssignmentOtherDTO> completeOtherUpload(
            @PathVariable Long id, @RequestBody(required = false) OtherFileCompleteRequest request) {
        return result(studentAssignmentCoreService.completeOtherUpload(CurrentUser.id(), id,
                request == null ? null : request.getUploadToken()));
    }

    /**
     * 删除其它作业附件。
     *
     * @param id     作业 id
     * @param fileId 附件记录 id
     * @return 其它作业
     */
    @DeleteMapping("/{id}/other/files/{fileId}")
    public ResponseResult<AssignmentOtherDTO> deleteOtherFile(@PathVariable Long id, @PathVariable Long fileId) {
        return result(studentAssignmentCoreService.deleteOtherFile(CurrentUser.id(), id, fileId));
    }

    /**
     * 提交其它作业；0 附件也可提交，截止前可重复提交。
     *
     * @param id      作业 id
     * @param request 学生说明
     * @return 其它作业
     */
    @PostMapping("/{id}/other/submit")
    public ResponseResult<AssignmentOtherDTO> submitOther(@PathVariable Long id,
                                                           @RequestBody(required = false) OtherSubmitRequest request) {
        return result(studentAssignmentCoreService.submitOther(CurrentUser.id(), id,
                request == null ? null : request.getNote()));
    }
}
