package cn.fish.cloud.classbuddy.webapp.textbook.converter;

import cn.fish.cloud.classbuddy.core.lesson.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDetailDTO;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.LessonSummaryResponse;
import cn.fish.cloud.classbuddy.webapp.textbook.entity.TextbookDetailResponse;
import cn.fish.cloud.classbuddy.webapp.textbook.entity.TextbookResponse;

/**
 * 课本响应转换器。
 */
public final class TextbookConverter {

    private TextbookConverter() {
    }

    /**
     * 业务对象转响应。
     *
     * @param dto 课本业务对象
     * @return 课本响应；入参为空时返回 null
     */
    public static TextbookResponse toResponse(TextbookDTO dto) {
        if (dto == null) {
            return null;
        }
        TextbookResponse response = new TextbookResponse();
        fill(response, dto);
        return response;
    }

    /**
     * 课本详情业务对象转响应。
     *
     * @param dto 课本详情业务对象
     * @return 课本详情响应；入参为空时返回 null
     */
    public static TextbookDetailResponse toDetailResponse(TextbookDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        TextbookDetailResponse response = new TextbookDetailResponse();
        fill(response, dto);
        response.setLessons(dto.getLessons() == null ? null
                : dto.getLessons().stream().map(TextbookConverter::toSummaryResponse).toList());
        return response;
    }

    /**
     * 课文摘要业务对象转响应。
     *
     * @param dto 课文摘要业务对象
     * @return 课文摘要响应；入参为空时返回 null
     */
    public static LessonSummaryResponse toSummaryResponse(LessonSummaryDTO dto) {
        if (dto == null) {
            return null;
        }
        LessonSummaryResponse response = new LessonSummaryResponse();
        response.setId(dto.getId());
        response.setUnitName(dto.getUnitName());
        response.setUnitSort(dto.getUnitSort());
        response.setTitle(dto.getTitle());
        response.setSentenceCount(dto.getSentenceCount());
        response.setAudioReady(dto.isAudioReady());
        return response;
    }

    private static void fill(TextbookResponse response, TextbookDTO dto) {
        response.setId(dto.getId());
        response.setName(dto.getName());
        response.setGrade(dto.getGrade());
        response.setSemester(dto.getSemester());
        response.setUnitCount(dto.getUnitCount());
        response.setLessonCount(dto.getLessonCount());
    }
}
