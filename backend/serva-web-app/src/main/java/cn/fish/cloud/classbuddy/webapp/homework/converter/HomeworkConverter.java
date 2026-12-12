package cn.fish.cloud.classbuddy.webapp.homework.converter;

import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ClassBriefDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ClassStudentDetailDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ClassStudentHomeworkDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkDetailDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkEditDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkLessonDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkListenTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSentenceDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSpeechResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSummaryDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskResultsDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkTaskSubmitResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.LessonTaskResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ListenLessonStateDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.ListenProgressResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.PendingWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.PublishHomeworkCommand;
import cn.fish.cloud.classbuddy.core.homework.entity.TeacherWritingDetailDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.SentenceResultDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.UpdateHomeworkCommand;
import cn.fish.cloud.classbuddy.core.homework.entity.WritingPhotoDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioLinkDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechErrorWordDTO;
import cn.fish.cloud.classbuddy.core.speech.entity.SpeechWordStatusDTO;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ClassBriefResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ClassStudentDetailResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ClassStudentHomeworkResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkAudioLinkResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkDetailResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkEditResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkLessonResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkListenTaskResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSaveRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSentenceResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSpeechResultResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSummaryResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkTaskResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkTaskResultsResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkTaskSubmitResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkUpdateRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkWritingResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.LessonTaskResultResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ListenLessonStateResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.ListenProgressResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.PendingWritingResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.SentenceResultResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.TeacherWritingDetailResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.WritingPhotoResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.WritingPhotoUploadResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechErrorWordResponse;
import cn.fish.cloud.classbuddy.webapp.speech.entity.SpeechWordStatusResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业响应/请求转换器。
 */
public final class HomeworkConverter {

    private HomeworkConverter() {
    }

    /**
     * 发布请求转命令。
     *
     * @param request 发布请求
     * @return 发布命令
     */
    public static PublishHomeworkCommand toPublishCommand(HomeworkSaveRequest request) {
        PublishHomeworkCommand command = new PublishHomeworkCommand();
        if (request != null) {
            command.setClassIds(request.getClassIds());
            command.setLessonIds(lessonIds(request.getLessons()));
            command.setWritingRequirement(request.getWritingRequirement());
            command.setDueAt(request.getDueAt());
        }
        return command;
    }

    /**
     * 修改请求转命令。
     *
     * @param request 修改请求
     * @return 修改命令
     */
    public static UpdateHomeworkCommand toUpdateCommand(HomeworkUpdateRequest request) {
        UpdateHomeworkCommand command = new UpdateHomeworkCommand();
        if (request != null) {
            command.setLessonIds(lessonIds(request.getLessons()));
            command.setWritingRequirement(request.getWritingRequirement());
            command.setDueAt(request.getDueAt());
        }
        return command;
    }

    /**
     * 老师编辑详情转响应。
     *
     * @param dto 编辑详情
     * @return 响应
     */
    public static HomeworkEditResponse toEditResponse(HomeworkEditDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkEditResponse response = new HomeworkEditResponse();
        copyEdit(dto, response);
        return response;
    }

    /**
     * 学生作业详情转响应。
     *
     * @param dto 学生作业详情
     * @return 响应
     */
    public static HomeworkDetailResponse toDetailResponse(HomeworkDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkDetailResponse response = new HomeworkDetailResponse();
        response.setId(dto.getId());
        response.setTitle(dto.getTitle());
        response.setWritingRequirement(dto.getWritingRequirement());
        response.setDueAt(dto.getDueAt());
        response.setPublishedAt(dto.getPublishedAt());
        response.setLessonVersion(0);
        response.setClassIds(dto.getClassIds());
        response.setClassNames(dto.getClassNames());
        for (int i = 0; i < dto.getClassIds().size(); i++) {
            ClassBriefResponse brief = new ClassBriefResponse();
            brief.setId(dto.getClassIds().get(i));
            brief.setName(i < dto.getClassNames().size() ? dto.getClassNames().get(i) : "");
            response.getClasses().add(brief);
        }
        for (HomeworkLessonDTO lesson : dto.getLessons()) {
            response.getLessons().add(toLessonResponse(lesson));
        }
        response.setListen(toListenTaskResponse(dto.getListen()));
        response.setRead(toTaskResponse(dto.getRead()));
        response.setRecite(toTaskResponse(dto.getRecite()));
        response.setWriting(toWritingResponse(dto.getWriting()));
        return response;
    }

    /**
     * 班级学生提交详情转响应。
     *
     * @param dto 学生提交详情
     * @return 响应；入参为空时返回 null
     */
    public static ClassStudentDetailResponse toClassStudentDetailResponse(ClassStudentDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        ClassStudentDetailResponse response = new ClassStudentDetailResponse();
        response.setClassId(dto.getClassId());
        response.setClassName(dto.getClassName());
        response.setMemberId(dto.getMemberId());
        response.setDisplayName(dto.getDisplayName());
        response.setJoined(dto.isJoined());
        response.setJoinedAt(dto.getJoinedAt());
        for (ClassStudentHomeworkDTO homework : dto.getHomeworks()) {
            response.getHomeworks().add(toClassStudentHomeworkResponse(homework));
        }
        return response;
    }

    /**
     * 学生单次作业提交详情转响应。
     *
     * @param dto 单次作业提交详情
     * @return 响应；入参为空时返回 null
     */
    public static ClassStudentHomeworkResponse toClassStudentHomeworkResponse(ClassStudentHomeworkDTO dto) {
        if (dto == null) {
            return null;
        }
        ClassStudentHomeworkResponse response = new ClassStudentHomeworkResponse();
        response.setHomeworkId(dto.getHomeworkId());
        response.setTitle(dto.getTitle());
        response.setPublishedAt(dto.getPublishedAt());
        response.setDueAt(dto.getDueAt());
        response.setListen(toListenTaskResponse(dto.getListen()));
        response.setRead(toTaskResultsResponse(dto.getRead()));
        response.setRecite(toTaskResultsResponse(dto.getRecite()));
        response.setWriting(toWritingResponse(dto.getWriting()));
        return response;
    }

    /**
     * 待批改书写任务转响应。
     *
     * @param dto 待批改书写任务
     * @return 响应；入参为空时返回 null
     */
    public static PendingWritingResponse toPendingWritingResponse(PendingWritingDTO dto) {
        if (dto == null) {
            return null;
        }
        PendingWritingResponse response = new PendingWritingResponse();
        copyPendingWriting(dto, response);
        return response;
    }

    /**
     * 老师直接批改书写详情转响应。
     *
     * @param dto 书写详情
     * @return 响应；入参为空时返回 null
     */
    public static TeacherWritingDetailResponse toTeacherWritingDetailResponse(TeacherWritingDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        TeacherWritingDetailResponse response = new TeacherWritingDetailResponse();
        copyPendingWriting(dto, response);
        response.setWriting(toWritingResponse(dto.getWriting()));
        return response;
    }

    /**
     * 作业快照音频直链转响应。
     *
     * @param dto 音频直链
     * @return 响应
     */
    public static HomeworkAudioLinkResponse toAudioLinkResponse(AudioLinkDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkAudioLinkResponse response = new HomeworkAudioLinkResponse();
        response.setAudioVersion(dto.audioVersion());
        response.setUrl(dto.url());
        response.setExpiresAt(dto.expiresAt());
        response.setSize(dto.size());
        response.setContentType(dto.contentType());
        response.setDurationMs(dto.durationMs());
        response.setFileName(dto.fileName());
        return response;
    }

    /**
     * 上传登记结果转响应。
     *
     * @param dto 上传登记结果
     * @return 响应
     */
    public static WritingPhotoUploadResponse toUploadGrantResponse(UploadGrantDTO dto) {
        if (dto == null) {
            return null;
        }
        WritingPhotoUploadResponse response = new WritingPhotoUploadResponse();
        response.setUploadToken(dto.uploadToken());
        response.setUrl(dto.url());
        response.setMethod(dto.method());
        response.setExpiresAt(dto.expiresAt());
        return response;
    }

    /**
     * 作业摘要转响应。
     *
     * @param dto 摘要
     * @return 响应
     */
    public static HomeworkSummaryResponse toSummaryResponse(HomeworkSummaryDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkSummaryResponse response = new HomeworkSummaryResponse();
        response.setId(dto.getId());
        response.setClassId(dto.getClassId());
        response.setTitle(dto.getTitle());
        response.setDueAt(dto.getDueAt());
        response.setPublishedAt(dto.getPublishedAt());
        response.setListenStatus(dto.getListenStatus());
        response.setReadStatus(dto.getReadStatus());
        response.setReciteStatus(dto.getReciteStatus());
        response.setWriteStatus(dto.getWriteStatus());
        response.setHasListen(dto.isHasListen());
        response.setReadAttempted(dto.getReadAttempted());
        response.setReadTotal(dto.getReadTotal());
        response.setReciteAttempted(dto.getReciteAttempted());
        response.setReciteTotal(dto.getReciteTotal());
        return response;
    }

    /**
     * 听力进度结果转响应。
     *
     * @param dto 结果
     * @return 响应
     */
    public static ListenProgressResponse toListenProgressResponse(ListenProgressResultDTO dto) {
        if (dto == null) {
            return null;
        }
        ListenProgressResponse response = new ListenProgressResponse();
        response.setLesson(toListenLessonState(dto.getLesson()));
        response.setTask(toListenTaskResponse(dto.getTask()));
        return response;
    }

    /**
     * 单句评测结果转响应。
     *
     * @param dto 结果
     * @return 响应
     */
    public static HomeworkSpeechResultResponse toSpeechResultResponse(HomeworkSpeechResultDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkSpeechResultResponse response = new HomeworkSpeechResultResponse();
        response.setSentence(toSentenceResult(dto.getSentence()));
        response.setTask(toTaskResponse(dto.getTask()));
        return response;
    }

    /**
     * 任务提交结果转响应。
     *
     * @param dto 结果
     * @return 响应
     */
    public static HomeworkTaskSubmitResponse toTaskSubmitResponse(HomeworkTaskSubmitResultDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkTaskSubmitResponse response = new HomeworkTaskSubmitResponse();
        response.setTask(toTaskResponse(dto.getTask()));
        return response;
    }

    /**
     * 逐句结果转响应。
     *
     * @param dto 结果
     * @return 响应
     */
    public static HomeworkTaskResultsResponse toTaskResultsResponse(HomeworkTaskResultsDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkTaskResultsResponse response = new HomeworkTaskResultsResponse();
        response.setTaskType(dto.getTaskType());
        response.setTask(toTaskResponse(dto.getTask()));
        for (LessonTaskResultDTO lesson : dto.getLessons()) {
            LessonTaskResultResponse lessonResponse = new LessonTaskResultResponse();
            lessonResponse.setLessonSnapshotId(lesson.getLessonSnapshotId());
            lessonResponse.setTitle(lesson.getTitle());
            for (SentenceResultDTO sentence : lesson.getSentences()) {
                lessonResponse.getSentences().add(toSentenceResult(sentence));
            }
            response.getLessons().add(lessonResponse);
        }
        return response;
    }

    private static void copyPendingWriting(PendingWritingDTO dto, PendingWritingResponse response) {
        response.setHomeworkId(dto.getHomeworkId());
        response.setHomeworkTitle(dto.getHomeworkTitle());
        response.setClassId(dto.getClassId());
        response.setClassName(dto.getClassName());
        response.setMemberId(dto.getMemberId());
        response.setStudentName(dto.getStudentName());
        response.setSubmittedAt(dto.getSubmittedAt());
    }

    private static void copyEdit(HomeworkEditDTO dto, HomeworkEditResponse response) {
        response.setId(dto.getId());
        response.setTitle(dto.getTitle());
        response.setWritingRequirement(dto.getWritingRequirement());
        response.setDueAt(dto.getDueAt());
        response.setPublishedAt(dto.getPublishedAt());
        response.setLessonVersion(dto.getLessonVersion());
        for (ClassBriefDTO brief : dto.getClasses()) {
            ClassBriefResponse classResponse = new ClassBriefResponse();
            classResponse.setId(brief.getId());
            classResponse.setName(brief.getName());
            response.getClasses().add(classResponse);
        }
        for (HomeworkLessonDTO lesson : dto.getLessons()) {
            response.getLessons().add(toLessonResponse(lesson));
        }
    }

    private static HomeworkLessonResponse toLessonResponse(HomeworkLessonDTO dto) {
        HomeworkLessonResponse response = new HomeworkLessonResponse();
        response.setId(dto.getId());
        response.setLessonId(dto.getLessonId());
        response.setTextbookName(dto.getTextbookName());
        response.setUnitName(dto.getUnitName());
        response.setTitle(dto.getTitle());
        response.setSort(dto.getSort());
        response.setAudioReady(dto.isAudioReady());
        response.setAudioVersion(dto.getAudioVersion());
        response.setAudioDurationMs(dto.getAudioDurationMs());
        for (HomeworkSentenceDTO sentence : dto.getSentences()) {
            HomeworkSentenceResponse sentenceResponse = new HomeworkSentenceResponse();
            sentenceResponse.setSeq(sentence.getSeq());
            sentenceResponse.setText(sentence.getText());
            sentenceResponse.setStartMs(sentence.getStartMs());
            sentenceResponse.setEndMs(sentence.getEndMs());
            response.getSentences().add(sentenceResponse);
        }
        return response;
    }

    private static HomeworkTaskResponse toTaskResponse(HomeworkTaskDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkTaskResponse response = new HomeworkTaskResponse();
        response.setTaskType(dto.getTaskType());
        response.setStatus(dto.getStatus());
        response.setSubmittedVersion(dto.getSubmittedVersion());
        response.setSubmittedAt(dto.getSubmittedAt());
        response.setAttemptedSentences(dto.getAttemptedSentences());
        response.setTotalSentences(dto.getTotalSentences());
        return response;
    }

    public static HomeworkListenTaskResponse toListenTaskResponse(HomeworkListenTaskDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkListenTaskResponse response = new HomeworkListenTaskResponse();
        response.setStatus(dto.getStatus());
        for (ListenLessonStateDTO state : dto.getLessons()) {
            response.getLessons().add(toListenLessonState(state));
        }
        return response;
    }

    private static ListenLessonStateResponse toListenLessonState(ListenLessonStateDTO dto) {
        if (dto == null) {
            return null;
        }
        ListenLessonStateResponse response = new ListenLessonStateResponse();
        response.setLessonSnapshotId(dto.getLessonSnapshotId());
        response.setTitle(dto.getTitle());
        response.setListenedMs(dto.getListenedMs());
        response.setCompleted(dto.isCompleted());
        return response;
    }

    public static HomeworkWritingResponse toWritingResponse(HomeworkWritingDTO dto) {
        if (dto == null) {
            return null;
        }
        HomeworkWritingResponse response = new HomeworkWritingResponse();
        response.setStatus(dto.getStatus());
        response.setSubmittedAt(dto.getSubmittedAt());
        response.setGradedAt(dto.getGradedAt());
        for (WritingPhotoDTO photo : dto.getPhotos()) {
            WritingPhotoResponse photoResponse = new WritingPhotoResponse();
            photoResponse.setId(photo.getId());
            photoResponse.setFileName(photo.getFileName());
            photoResponse.setContentType(photo.getContentType());
            photoResponse.setSize(photo.getSize());
            photoResponse.setSort(photo.getSort());
            photoResponse.setUrl(photo.getUrl());
            photoResponse.setExpiresAt(photo.getExpiresAt());
            response.getPhotos().add(photoResponse);
        }
        return response;
    }

    public static SentenceResultResponse toSentenceResult(SentenceResultDTO dto) {
        if (dto == null) {
            return null;
        }
        SentenceResultResponse response = new SentenceResultResponse();
        response.setSeq(dto.getSeq());
        response.setText(dto.getText());
        response.setWords(toWordStatuses(dto.getWords()));
        response.setProblemWords(toProblems(dto.getProblemWords()));
        response.setBestWords(toWordStatuses(dto.getBestWords()));
        response.setBestProblemWords(toProblems(dto.getBestProblemWords()));
        response.setBestProblemCount(dto.getBestProblemCount());
        response.setAttempts(dto.getAttempts());
        response.setLastAttemptAt(dto.getLastAttemptAt());
        return response;
    }

    private static List<SpeechWordStatusResponse> toWordStatuses(List<SpeechWordStatusDTO> dtos) {
        List<SpeechWordStatusResponse> responses = new ArrayList<>();
        if (dtos == null) {
            return responses;
        }
        for (SpeechWordStatusDTO dto : dtos) {
            if (dto == null) {
                continue;
            }
            SpeechWordStatusResponse response = new SpeechWordStatusResponse();
            response.setWord(dto.getWord());
            response.setStatus(dto.getStatus());
            responses.add(response);
        }
        return responses;
    }

    private static List<SpeechErrorWordResponse> toProblems(List<SpeechErrorWordDTO> dtos) {
        List<SpeechErrorWordResponse> responses = new ArrayList<>();
        if (dtos == null) {
            return responses;
        }
        for (SpeechErrorWordDTO dto : dtos) {
            if (dto == null) {
                continue;
            }
            SpeechErrorWordResponse response = new SpeechErrorWordResponse();
            response.setWord(dto.getWord());
            response.setType(dto.getType());
            responses.add(response);
        }
        return responses;
    }

    private static List<Long> lessonIds(List<cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkLessonItemRequest>
                                                lessons) {
        if (lessons == null) {
            return null;
        }
        List<Long> ids = new ArrayList<>(lessons.size());
        for (cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkLessonItemRequest lesson : lessons) {
            ids.add(lesson == null ? null : lesson.getLessonId());
        }
        return ids;
    }
}
