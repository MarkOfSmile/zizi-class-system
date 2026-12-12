package cn.fish.cloud.classbuddy.core.homework;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkDetailDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSpeechResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSummaryDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskResultsDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskSubmitResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ListenProgressResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SpeechEvaluationCommand;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioLinkDTO;

/**
 * 学生作业核心服务：列表、详情、音频、听力、读/背评测与书写。
 */
public interface StudentHomeworkCoreService {

    /**
     * 班级作业分页。
     *
     * @param userId  学生用户 id
     * @param classId 班级 id
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 作业摘要分页
     */
    PageData<HomeworkSummaryDTO> listByClass(Long userId, Long classId, long pageNum, long pageSize);

    /**
     * 统计学生在某班待完成作业数。
     *
     * @param userId  学生用户 id
     * @param classId 班级 id
     * @return 待完成数
     */
    long countPending(Long userId, Long classId);

    /**
     * 作业详情。
     *
     * @param userId     学生用户 id
     * @param homeworkId 作业 id
     * @return 作业详情
     */
    HomeworkDetailDTO detail(Long userId, Long homeworkId);

    /**
     * 签发作业快照音频的读取直链；学生需可见，老师需为作业发布者。
     *
     * @param userId           当前用户 id
     * @param homeworkId       作业 id
     * @param lessonSnapshotId 快照 id
     * @return 音频版本、直链与元数据
     */
    AudioLinkDTO audioLink(Long userId, Long homeworkId, Long lessonSnapshotId);

    /**
     * 上报听力进度，保存最大值并返回完成状态。
     *
     * @param userId           学生用户 id
     * @param homeworkId       作业 id
     * @param lessonSnapshotId 快照 id
     * @param positionMs       当前播放位置（毫秒）
     * @return 进度与任务状态
     */
    ListenProgressResultDTO saveListenProgress(Long userId, Long homeworkId, Long lessonSnapshotId,
                                               Integer positionMs);

    /**
     * 上报读/背单句评测结果并更新最近/最好一次。
     *
     * @param userId     学生用户 id
     * @param homeworkId 作业 id
     * @param command    结果上报命令
     * @return 本句结果与任务进度
     */
    HomeworkSpeechResultDTO evaluate(Long userId, Long homeworkId, SpeechEvaluationCommand command);

    /**
     * 提交读/背任务；未完成返回 16006。
     *
     * @param userId     学生用户 id
     * @param homeworkId 作业 id
     * @param taskType   任务类型：2 读，3 背
     * @return 提交后的任务状态
     */
    HomeworkTaskSubmitResultDTO submitTask(Long userId, Long homeworkId, Integer taskType);

    /**
     * 查询读/背任务逐句结果。
     *
     * @param userId     学生用户 id
     * @param homeworkId 作业 id
     * @param taskType   任务类型：2 读，3 背
     * @return 逐句结果
     */
    HomeworkTaskResultsDTO taskResults(Long userId, Long homeworkId, Integer taskType);

    /**
     * 查询书写任务状态与照片。
     *
     * @param userId     学生用户 id
     * @param homeworkId 作业 id
     * @return 书写任务
     */
    HomeworkWritingDTO writing(Long userId, Long homeworkId);

    /**
     * 申请书写照片的上传登记：校验格式、大小与张数，返回凭证与直传地址。
     *
     * @param userId      学生用户 id
     * @param homeworkId  作业 id
     * @param fileName    原始文件名
     * @param contentType 原始 Content-Type
     * @param size        文件大小（字节）
     * @return 上传登记凭证与直传地址
     */
    UploadGrantDTO requestWritingPhotoUpload(Long userId, Long homeworkId, String fileName, String contentType,
                                             long size);

    /**
     * 登记直传的书写照片：校验凭证并转正，事务内写入书写任务与照片记录。
     *
     * @param userId      学生用户 id
     * @param homeworkId  作业 id
     * @param uploadToken 上传登记凭证
     * @return 书写任务
     */
    HomeworkWritingDTO completeWritingPhotoUpload(Long userId, Long homeworkId, String uploadToken);

    /**
     * 删除书写照片。
     *
     * @param userId     学生用户 id
     * @param homeworkId 作业 id
     * @param photoId    照片 id
     * @return 书写任务
     */
    HomeworkWritingDTO deleteWritingPhoto(Long userId, Long homeworkId, Long photoId);

    /**
     * 提交书写作业。
     *
     * @param userId     学生用户 id
     * @param homeworkId 作业 id
     * @return 书写任务
     */
    HomeworkWritingDTO submitWriting(Long userId, Long homeworkId);
}
