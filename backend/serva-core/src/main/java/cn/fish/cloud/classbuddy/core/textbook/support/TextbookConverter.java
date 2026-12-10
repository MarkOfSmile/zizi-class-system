package cn.fish.cloud.classbuddy.core.textbook.support;

import cn.fish.cloud.classbuddy.core.lesson.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDetailDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;

import java.util.List;

/**
 * 课本对象转换器。
 */
public final class TextbookConverter {

    private TextbookConverter() {
    }

    /**
     * 实体转业务对象。
     *
     * @param entity      课本实体
     * @param unitCount   单元数
     * @param lessonCount 课文数
     * @return 课本业务对象；入参为空时返回 null
     */
    public static TextbookDTO toDto(TextbookEntity entity, int unitCount, int lessonCount) {
        if (entity == null) {
            return null;
        }
        TextbookDTO dto = new TextbookDTO();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setGrade(entity.getGrade());
        dto.setSemester(entity.getSemester());
        dto.setUnitCount(unitCount);
        dto.setLessonCount(lessonCount);
        return dto;
    }

    /**
     * 实体转课本详情业务对象。
     *
     * @param entity      课本实体
     * @param unitCount   单元数
     * @param lessonCount 课文数
     * @param lessons     课文摘要列表
     * @return 课本详情业务对象；入参为空时返回 null
     */
    public static TextbookDetailDTO toDetailDto(TextbookEntity entity, int unitCount, int lessonCount,
                                                List<LessonSummaryDTO> lessons) {
        if (entity == null) {
            return null;
        }
        TextbookDetailDTO dto = new TextbookDetailDTO();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setGrade(entity.getGrade());
        dto.setSemester(entity.getSemester());
        dto.setUnitCount(unitCount);
        dto.setLessonCount(lessonCount);
        dto.setLessons(lessons == null ? List.of() : List.copyOf(lessons));
        return dto;
    }
}
