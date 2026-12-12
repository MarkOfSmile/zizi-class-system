package cn.fish.cloud.classbuddy.core.lesson.support;

import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.LessonDetailDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.SentenceDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;

import java.util.List;

/**
 * 课文对象转换器。
 */
public final class LessonConverter {

    private LessonConverter() {
    }

    /**
     * 实体转课文摘要。
     *
     * @param entity 课文实体
     * @return 课文摘要；入参为空时返回 null
     */
    public static LessonSummaryDTO toSummary(LessonEntity entity) {
        if (entity == null) {
            return null;
        }
        LessonSummaryDTO dto = new LessonSummaryDTO();
        dto.setId(entity.getId());
        dto.setUnitName(entity.getUnitName());
        dto.setUnitSort(entity.getUnitSort());
        dto.setTitle(entity.getTitle());
        dto.setSentenceCount(entity.getSentenceCount());
        dto.setAudioReady(isAudioReady(entity));
        return dto;
    }

    /**
     * 实体转句子业务对象。
     *
     * @param entity 句子实体
     * @return 句子业务对象；入参为空时返回 null
     */
    public static SentenceDTO toSentenceDto(LessonSentenceEntity entity) {
        if (entity == null) {
            return null;
        }
        SentenceDTO dto = new SentenceDTO();
        dto.setId(entity.getId());
        dto.setSeq(entity.getSeq());
        dto.setText(entity.getText());
        dto.setStartMs(entity.getStartMs());
        dto.setEndMs(entity.getEndMs());
        return dto;
    }

    /**
     * 实体转课文详情业务对象。
     *
     * @param lesson       课文实体
     * @param textbookName 课本名称
     * @param sentences    句子实体列表（按句序）
     * @return 课文详情；入参为空时返回 null
     */
    public static LessonDetailDTO toDetail(LessonEntity lesson, String textbookName,
                                           List<LessonSentenceEntity> sentences) {
        if (lesson == null) {
            return null;
        }
        LessonDetailDTO dto = new LessonDetailDTO();
        fillDetail(dto, lesson, textbookName, sentences);
        return dto;
    }

    /**
     * 实体转管理端课文详情业务对象。
     *
     * @param lesson       课文实体
     * @param textbookName 课本名称
     * @param sentences    句子实体列表（按句序）
     * @return 管理端课文详情；入参为空时返回 null
     */
    public static AdminLessonDTO toAdmin(LessonEntity lesson, String textbookName,
                                         List<LessonSentenceEntity> sentences) {
        if (lesson == null) {
            return null;
        }
        AdminLessonDTO dto = new AdminLessonDTO();
        fillDetail(dto, lesson, textbookName, sentences);
        dto.setAudioFileName(lesson.getAudioFileName());
        dto.setAudioSize(lesson.getAudioSize());
        dto.setAudioContentType(lesson.getAudioContentType());
        dto.setAudioUploadedAt(lesson.getAudioUploadedAt());
        return dto;
    }

    /**
     * 判断课文示范音频是否就绪。
     *
     * @param entity 课文实体
     * @return 就绪返回 true
     */
    public static boolean isAudioReady(LessonEntity entity) {
        return entity != null && Integer.valueOf(1).equals(entity.getAudioReady());
    }

    private static void fillDetail(LessonDetailDTO dto, LessonEntity lesson, String textbookName,
                                   List<LessonSentenceEntity> sentences) {
        dto.setId(lesson.getId());
        dto.setTextbookId(lesson.getTextbookId());
        dto.setTextbookName(textbookName);
        dto.setUnitName(lesson.getUnitName());
        dto.setTitle(lesson.getTitle());
        dto.setSentenceCount(lesson.getSentenceCount());
        dto.setAudioReady(isAudioReady(lesson));
        dto.setAudioDurationMs(lesson.getAudioDurationMs());
        dto.setAudioVersion(lesson.getAudioFileId());
        dto.setSentences(sentences == null ? List.of() : sentences.stream().map(LessonConverter::toSentenceDto).toList());
    }
}
