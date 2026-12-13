package cn.fish.cloud.classbuddy.webapp.summary.converter;

import cn.fish.cloud.classbuddy.core.summary.entity.SummaryAssignmentSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryCorrectionDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryRowDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryStudentDetailDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.WeeklySummaryDTO;
import cn.fish.cloud.classbuddy.webapp.summary.entity.SummaryAssignmentResponse;
import cn.fish.cloud.classbuddy.webapp.summary.entity.SummaryCorrectionResponse;
import cn.fish.cloud.classbuddy.webapp.summary.entity.SummaryRowResponse;
import cn.fish.cloud.classbuddy.webapp.summary.entity.SummaryStudentDetailResponse;
import cn.fish.cloud.classbuddy.webapp.summary.entity.WeeklySummaryResponse;

/**
 * 周汇总响应转换器。
 */
public final class WeeklySummaryConverter {

    private WeeklySummaryConverter() {
    }

    /**
     * 周汇总业务对象转响应。
     *
     * @param dto 汇总业务对象
     * @return 汇总响应
     */
    public static WeeklySummaryResponse toResponse(WeeklySummaryDTO dto) {
        if (dto == null) {
            return null;
        }
        WeeklySummaryResponse response = new WeeklySummaryResponse();
        response.setId(dto.getId());
        response.setClassId(dto.getClassId());
        response.setClassName(dto.getClassName());
        response.setWeekStart(dto.getWeekStart());
        response.setWeekEnd(dto.getWeekEnd());
        response.setStatus(dto.getStatus());
        response.setLessonNames(dto.getLessonNames());
        response.setGeneratedAt(dto.getGeneratedAt());
        response.setUpdatedAt(dto.getUpdatedAt());
        response.setFinalizedAt(dto.getFinalizedAt());
        for (SummaryRowDTO row : dto.getRows()) {
            response.getRows().add(toRowResponse(row));
        }
        return response;
    }

    /**
     * 学生详情业务对象转响应。
     *
     * @param dto 学生详情
     * @return 学生详情响应
     */
    public static SummaryStudentDetailResponse toStudentDetailResponse(SummaryStudentDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        SummaryStudentDetailResponse response = new SummaryStudentDetailResponse();
        response.setMemberId(dto.getMemberId());
        response.setDisplayName(dto.getDisplayName());
        response.setWeekStart(dto.getWeekStart());
        response.setWeekEnd(dto.getWeekEnd());
        response.setListenStatus(dto.getListenStatus());
        response.setReadStatus(dto.getReadStatus());
        response.setReciteStatus(dto.getReciteStatus());
        for (SummaryAssignmentSnapshotDTO assignment : dto.getAssignments()) {
            response.getAssignments().add(toAssignmentResponse(assignment));
        }
        return response;
    }

    private static SummaryRowResponse toRowResponse(SummaryRowDTO dto) {
        SummaryRowResponse response = new SummaryRowResponse();
        response.setMemberId(dto.getMemberId());
        response.setDisplayName(dto.getDisplayName());
        response.setListenStatus(dto.getListenStatus());
        response.setReadStatus(dto.getReadStatus());
        response.setReciteStatus(dto.getReciteStatus());
        response.setSortOrder(dto.getSortOrder());
        for (SummaryCorrectionDTO correction : dto.getCorrections()) {
            SummaryCorrectionResponse correctionResponse = new SummaryCorrectionResponse();
            correctionResponse.setKind(correction.getKind());
            correctionResponse.setFlag(correction.getFlag());
            correctionResponse.setWord(correction.getWord());
            correctionResponse.setType(correction.getType());
            response.getCorrections().add(correctionResponse);
        }
        return response;
    }

    private static SummaryAssignmentResponse toAssignmentResponse(SummaryAssignmentSnapshotDTO dto) {
        SummaryAssignmentResponse response = new SummaryAssignmentResponse();
        response.setAssignmentId(dto.getAssignmentId());
        response.setTitle(dto.getTitle());
        response.setReadStatus(dto.getReadStatus());
        response.setReciteStatus(dto.getReciteStatus());
        response.setReadDone(dto.getReadDone());
        response.setReadTotal(dto.getReadTotal());
        response.setReciteDone(dto.getReciteDone());
        response.setReciteTotal(dto.getReciteTotal());
        return response;
    }
}
