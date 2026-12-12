package cn.fish.cloud.classbuddy.webadmin.textbook.converter;

import cn.fish.cloud.classbuddy.core.lesson.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDetailDTO;
import cn.fish.cloud.classbuddy.webadmin.textbook.entity.WebAdminLessonSummaryResponse;
import cn.fish.cloud.classbuddy.webadmin.textbook.entity.WebAdminTextbookDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.textbook.entity.WebAdminTextbookResponse;

/**
 * 管理端课本响应转换器。
 */
public final class WebAdminTextbookConverter {

    private WebAdminTextbookConverter() {
    }

    /**
     * 业务对象转响应。
     *
     * @param dto 课本业务对象
     * @return 课本响应；入参为空时返回 null
     */
    public static WebAdminTextbookResponse toResponse(TextbookDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminTextbookResponse response = new WebAdminTextbookResponse();
        fill(response, dto);
        return response;
    }

    /**
     * 课本详情业务对象转响应。
     *
     * @param dto 课本详情业务对象
     * @return 课本详情响应；入参为空时返回 null
     */
    public static WebAdminTextbookDetailResponse toDetailResponse(TextbookDetailDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminTextbookDetailResponse response = new WebAdminTextbookDetailResponse();
        fill(response, dto);
        response.setLessons(dto.getLessons() == null ? null
                : dto.getLessons().stream().map(WebAdminTextbookConverter::toSummaryResponse).toList());
        return response;
    }

    /**
     * 课文摘要业务对象转响应。
     *
     * @param dto 课文摘要业务对象
     * @return 课文摘要响应；入参为空时返回 null
     */
    public static WebAdminLessonSummaryResponse toSummaryResponse(LessonSummaryDTO dto) {
        if (dto == null) {
            return null;
        }
        WebAdminLessonSummaryResponse response = new WebAdminLessonSummaryResponse();
        response.setId(dto.getId());
        response.setUnitName(dto.getUnitName());
        response.setUnitSort(dto.getUnitSort());
        response.setTitle(dto.getTitle());
        response.setSentenceCount(dto.getSentenceCount());
        response.setAudioReady(dto.isAudioReady());
        return response;
    }

    private static void fill(WebAdminTextbookResponse response, TextbookDTO dto) {
        response.setId(dto.getId());
        response.setName(dto.getName());
        response.setGrade(dto.getGrade());
        response.setSemester(dto.getSemester());
        response.setUnitCount(dto.getUnitCount());
        response.setLessonCount(dto.getLessonCount());
    }
}
