package cn.fish.cloud.classbuddy.webadmin.lesson.converter;

import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioLinkDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioUploadDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.LessonDetailDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.SaveLessonCommand;
import cn.fish.cloud.classbuddy.core.lesson.entity.SentenceDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.SentenceInput;
import cn.fish.cloud.classbuddy.core.lesson.entity.TimingInput;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminAudioLinkResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminAudioUploadGrantResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonAudioResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminLessonSaveRequest;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminSentenceResponse;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminSentenceSaveRequest;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminTimingItemRequest;
import cn.fish.cloud.classbuddy.webadmin.lesson.entity.WebAdminTimingSaveRequest;

import java.util.List;

/**
 * 管理端课文请求/响应转换器。
 */
public final class WebAdminLessonConverter {

    private WebAdminLessonConverter() {
    }

    /**
     * 管理端课文详情转响应。
     *
     * @param dto 管理端课文详情
     * @return 课文详情响应；入参为空时返回 null
     */
    public static WebAdminLessonDetailResponse toDetailResponse(AdminLessonDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminLessonDetailResponse response = new WebAdminLessonDetailResponse();
        fill(response, dto);
        response.setAudioFileName(dto.getAudioFileName());
        response.setAudioSize(dto.getAudioSize());
        response.setAudioContentType(dto.getAudioContentType());
        response.setAudioUploadedAt(dto.getAudioUploadedAt());
        return response;
    }

    /**
     * 音频上传结果转响应。
     *
     * @param dto 音频上传结果
     * @return 音频上传响应；入参为空时返回 null
     */
    public static WebAdminLessonAudioResponse toAudioResponse(AudioUploadDTO dto) {
        if (dto == null || dto.lesson() == null) {
            return null;
        }
        WebAdminLessonAudioResponse response = new WebAdminLessonAudioResponse();
        fill(response, dto.lesson());
        response.setAudioFileName(dto.lesson().getAudioFileName());
        response.setAudioSize(dto.lesson().getAudioSize());
        response.setAudioContentType(dto.lesson().getAudioContentType());
        response.setAudioUploadedAt(dto.lesson().getAudioUploadedAt());
        response.setEstimatedCount(dto.estimatedCount());
        return response;
    }

    /**
     * 上传登记结果转响应。
     *
     * @param dto 上传登记结果
     * @return 上传凭证与直传地址；入参为空时返回 null
     */
    public static WebAdminAudioUploadGrantResponse toUploadGrantResponse(UploadGrantDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminAudioUploadGrantResponse response = new WebAdminAudioUploadGrantResponse();
        response.setUploadToken(dto.uploadToken());
        response.setUrl(dto.url());
        response.setMethod(dto.method());
        response.setExpiresAt(dto.expiresAt());
        return response;
    }

    /**
     * 音频直链业务对象转响应。
     *
     * @param dto 音频直链业务对象
     * @return 音频版本、直链与元数据；入参为空时返回 null
     */
    public static WebAdminAudioLinkResponse toAudioLinkResponse(AudioLinkDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminAudioLinkResponse response = new WebAdminAudioLinkResponse();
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
     * 课文保存请求转 core 命令。
     *
     * @param request 课文保存请求
     * @return core 命令；入参为空时返回空命令
     */
    public static SaveLessonCommand toCommand(WebAdminLessonSaveRequest request) {
        SaveLessonCommand command = new SaveLessonCommand();
        if (request == null) {
            return command;
        }
        command.setUnitName(request.getUnitName());
        command.setTitle(request.getTitle());
        command.setContent(request.getContent());
        List<WebAdminSentenceSaveRequest> sentences = request.getSentences();
        command.setSentences(sentences == null ? null : sentences.stream()
                .map(WebAdminLessonConverter::toSentenceInput)
                .toList());
        return command;
    }

    /**
     * 时间轴保存请求转 core 输入。
     *
     * @param request 时间轴保存请求
     * @return 时间轴输入；入参为空时返回空列表
     */
    public static List<TimingInput> toTimingInputs(WebAdminTimingSaveRequest request) {
        if (request == null || request.getTimings() == null) {
            return List.of();
        }
        return request.getTimings().stream().map(WebAdminLessonConverter::toTimingInput).toList();
    }

    private static SentenceInput toSentenceInput(WebAdminSentenceSaveRequest request) {
        SentenceInput input = new SentenceInput();
        if (request == null) {
            return input;
        }
        input.setId(request.getId());
        input.setText(request.getText());
        return input;
    }

    private static TimingInput toTimingInput(WebAdminTimingItemRequest request) {
        if (request == null) {
            return new TimingInput(null, null, null);
        }
        return new TimingInput(request.getSentenceId(), request.getStartMs(), request.getEndMs());
    }

    private static void fill(WebAdminLessonDetailResponse response, LessonDetailDTO dto) {
        response.setId(dto.getId());
        response.setTextbookId(dto.getTextbookId());
        response.setTextbookName(dto.getTextbookName());
        response.setUnitName(dto.getUnitName());
        response.setTitle(dto.getTitle());
        response.setSentenceCount(dto.getSentenceCount());
        response.setAudioReady(dto.isAudioReady());
        response.setAudioDurationMs(dto.getAudioDurationMs());
        response.setAudioVersion(dto.getAudioVersion());
        response.setSentences(dto.getSentences() == null ? null
                : dto.getSentences().stream().map(WebAdminLessonConverter::toSentenceResponse).toList());
    }

    private static WebAdminSentenceResponse toSentenceResponse(SentenceDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminSentenceResponse response = new WebAdminSentenceResponse();
        response.setId(dto.getId());
        response.setSeq(dto.getSeq());
        response.setText(dto.getText());
        response.setStartMs(dto.getStartMs());
        response.setEndMs(dto.getEndMs());
        return response;
    }
}
