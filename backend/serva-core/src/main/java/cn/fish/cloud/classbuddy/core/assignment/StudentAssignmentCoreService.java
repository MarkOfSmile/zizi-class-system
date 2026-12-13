package cn.fish.cloud.classbuddy.core.assignment;

import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentDetailDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOverviewDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentRecordingResultDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionRecordingsDTO;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;

/**
 * 学生作业核心服务：首页聚合、作业详情、整段读/背评测与其它作业。
 */
public interface StudentAssignmentCoreService {

    /**
     * 学生首页作业聚合：已加入班级、课本预览与跨班作业任务。
     *
     * @param userId 学生用户 id
     * @return 首页聚合
     */
    AssignmentOverviewDTO overview(Long userId);

    /**
     * 作业详情：板块快照、读/背指标、其它说明与本人完成状态。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @return 作业详情
     */
    AssignmentDetailDTO detail(Long userId, Long assignmentId);

    /**
     * 提交一次整段读/背评测结果，解析完整报告并落库。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @param sectionId    板块快照 id
     * @param mode         模式：1 读，2 背
     * @param rawResult    SDK 原始 JSON 字符串
     * @return 本次录音与板块进度
     */
    AssignmentRecordingResultDTO submitRecording(Long userId, Long assignmentId, Long sectionId, Integer mode,
                                                 String rawResult);

    /**
     * 本人在某板块某模式下的全部录音与报告；mode 为空时优先读，其次背。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @param sectionId    板块快照 id
     * @param mode         模式：1 读，2 背；为空时按板块开关推断
     * @return 录音列表与板块进度
     */
    AssignmentSectionRecordingsDTO sectionRecordings(Long userId, Long assignmentId, Long sectionId,
                                                     Integer mode);

    /**
     * 其它作业状态、附件与批改结果。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @return 其它作业；未提交时返回默认空状态
     */
    AssignmentOtherDTO other(Long userId, Long assignmentId);

    /**
     * 申请其它作业附件直传凭证。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @param fileName     原始文件名
     * @param contentType  内容类型（image/jpeg、image/png、image/webp）
     * @param size         文件大小（1~20MB）
     * @return 上传登记凭证与直传地址
     */
    UploadGrantDTO requestOtherUpload(Long userId, Long assignmentId, String fileName, String contentType,
                                      Long size);

    /**
     * 登记直传完成的其它作业附件。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @param uploadToken  上传登记凭证
     * @return 其它作业
     */
    AssignmentOtherDTO completeOtherUpload(Long userId, Long assignmentId, String uploadToken);

    /**
     * 删除其它作业附件；已批改时回到待批改。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @param fileId       附件记录 id
     * @return 其它作业
     */
    AssignmentOtherDTO deleteOtherFile(Long userId, Long assignmentId, Long fileId);

    /**
     * 提交其它作业；0 附件也可提交，已批改后修改回到待批改。
     *
     * @param userId       学生用户 id
     * @param assignmentId 作业 id
     * @param note         学生说明（0~500 字）
     * @return 其它作业
     */
    AssignmentOtherDTO submitOther(Long userId, Long assignmentId, String note);
}
