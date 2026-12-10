package cn.fish.cloud.classbuddy.webapp.reading.converter;

import cn.fish.cloud.classbuddy.core.reading.entity.CreateReadingRecordCommand;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordAggregateDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordDetailDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordSummaryDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.SnapshotSentenceDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.WordIssueDTO;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordAggregateResponse;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordDetailResponse;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordSaveRequest;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordSummaryResponse;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingSentenceRequest;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingSentenceResponse;
import cn.fish.cloud.classbuddy.webapp.reading.entity.WordIssueRequest;
import cn.fish.cloud.classbuddy.webapp.reading.entity.WordIssueResponse;

import java.util.List;

/**
 * 朗读记录请求/响应转换器。
 */
public final class ReadingRecordConverter {

    private ReadingRecordConverter() {
    }

    /**
     * 新建记录请求转 core 命令。
     *
     * @param request 新建记录请求
     * @return core 命令；入参为空时返回空命令
     */
    public static CreateReadingRecordCommand toCommand(ReadingRecordSaveRequest request) {
        CreateReadingRecordCommand command = new CreateReadingRecordCommand();
        if (request == null) {
            return command;
        }
        command.setLessonId(request.getLessonId());
        command.setTextbookName(request.getTextbookName());
        command.setUnitName(request.getUnitName());
        command.setLessonTitle(request.getLessonTitle());
        command.setTotalCount(request.getTotalCount());
        command.setSentences(request.getSentences() == null ? null
                : request.getSentences().stream().map(ReadingRecordConverter::toSnapshot).toList());
        return command;
    }

    /**
     * 记录摘要业务对象转响应。
     *
     * @param dto 摘要业务对象
     * @return 摘要响应；入参为空时返回 null
     */
    public static ReadingRecordSummaryResponse toSummaryResponse(ReadingRecordSummaryDTO dto) {
        if (dto == null) {
            return null;
        }
        ReadingRecordSummaryResponse response = new ReadingRecordSummaryResponse();
        fillSummary(response, dto);
        return response;
    }

    /**
     * 记录详情业务对象转响应。
     *
     * @param dto 详情业务对象
     * @return 详情响应；入参为空时返回 null
     */
    public static ReadingRecordDetailResponse toDetailResponse(ReadingRecordDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        ReadingRecordDetailResponse response = new ReadingRecordDetailResponse();
        fillSummary(response, dto);
        response.setTextbookName(dto.getTextbookName());
        response.setUnitName(dto.getUnitName());
        response.setLessonTitle(dto.getLessonTitle());
        response.setSentences(dto.getSentences() == null ? List.of()
                : dto.getSentences().stream().map(ReadingRecordConverter::toSentenceResponse).toList());
        return response;
    }

    /**
     * 聚合业务对象转响应。
     *
     * @param dto 聚合业务对象
     * @return 聚合响应；入参为空时返回 null
     */
    public static ReadingRecordAggregateResponse toAggregateResponse(ReadingRecordAggregateDTO dto) {
        if (dto == null) {
            return null;
        }
        ReadingRecordAggregateResponse response = new ReadingRecordAggregateResponse();
        response.setLessonId(dto.getLessonId());
        response.setTextbookName(dto.getTextbookName());
        response.setUnitName(dto.getUnitName());
        response.setLessonTitle(dto.getLessonTitle());
        response.setLastScore(dto.getLastScore());
        response.setPracticeCount(dto.getPracticeCount());
        response.setLastPracticedAt(dto.getLastPracticedAt());
        return response;
    }

    private static SnapshotSentenceDTO toSnapshot(ReadingSentenceRequest request) {
        if (request == null) {
            return null;
        }
        SnapshotSentenceDTO dto = new SnapshotSentenceDTO();
        dto.setSeq(request.getSeq());
        dto.setText(request.getText());
        dto.setScore(request.getScore());
        dto.setErrorWords(request.getErrorWords() == null ? null
                : request.getErrorWords().stream().map(ReadingRecordConverter::toWordIssue).toList());
        return dto;
    }

    private static WordIssueDTO toWordIssue(WordIssueRequest request) {
        if (request == null) {
            return null;
        }
        WordIssueDTO dto = new WordIssueDTO();
        dto.setWord(request.getWord());
        dto.setType(request.getType());
        return dto;
    }

    private static ReadingSentenceResponse toSentenceResponse(SnapshotSentenceDTO dto) {
        if (dto == null) {
            return null;
        }
        ReadingSentenceResponse response = new ReadingSentenceResponse();
        response.setSeq(dto.getSeq());
        response.setText(dto.getText());
        response.setScore(dto.getScore());
        response.setErrorWords(dto.getErrorWords() == null ? List.of()
                : dto.getErrorWords().stream().map(ReadingRecordConverter::toWordResponse).toList());
        return response;
    }

    private static WordIssueResponse toWordResponse(WordIssueDTO dto) {
        if (dto == null) {
            return null;
        }
        WordIssueResponse response = new WordIssueResponse();
        response.setWord(dto.getWord());
        response.setType(dto.getType());
        return response;
    }

    private static void fillSummary(ReadingRecordSummaryResponse response, ReadingRecordSummaryDTO dto) {
        response.setId(dto.getId());
        response.setTotalScore(dto.getTotalScore());
        response.setPracticedCount(dto.getPracticedCount());
        response.setTotalCount(dto.getTotalCount());
        response.setCompleted(dto.isCompleted());
        response.setPracticedAt(dto.getPracticedAt());
    }
}
