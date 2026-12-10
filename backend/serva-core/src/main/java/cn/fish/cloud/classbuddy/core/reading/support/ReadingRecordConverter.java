package cn.fish.cloud.classbuddy.core.reading.support;

import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordAggregateDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordDetailDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordSummaryDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.SnapshotSentenceDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordAggregateRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordEntity;

import java.util.List;

/**
 * 朗读记录对象转换器。
 */
public final class ReadingRecordConverter {

    private ReadingRecordConverter() {
    }

    /**
     * 记录实体转摘要业务对象。
     *
     * @param entity 记录实体
     * @return 摘要业务对象；入参为空时返回 null
     */
    public static ReadingRecordSummaryDTO toSummary(ReadingRecordEntity entity) {
        if (entity == null) {
            return null;
        }
        ReadingRecordSummaryDTO dto = new ReadingRecordSummaryDTO();
        fillSummary(dto, entity);
        return dto;
    }

    /**
     * 记录实体与快照转详情业务对象。
     *
     * @param entity    记录实体
     * @param sentences 句子快照
     * @return 详情业务对象；入参为空时返回 null
     */
    public static ReadingRecordDetailDTO toDetail(ReadingRecordEntity entity, List<SnapshotSentenceDTO> sentences) {
        if (entity == null) {
            return null;
        }
        ReadingRecordDetailDTO dto = new ReadingRecordDetailDTO();
        fillSummary(dto, entity);
        dto.setTextbookName(entity.getTextbookName());
        dto.setUnitName(entity.getUnitName());
        dto.setLessonTitle(entity.getLessonTitle());
        dto.setSentences(sentences == null ? List.of() : sentences);
        return dto;
    }

    /**
     * 聚合行转业务对象。
     *
     * @param row 聚合行
     * @return 聚合业务对象；入参为空时返回 null
     */
    public static ReadingRecordAggregateDTO toAggregate(ReadingRecordAggregateRow row) {
        if (row == null) {
            return null;
        }
        ReadingRecordAggregateDTO dto = new ReadingRecordAggregateDTO();
        dto.setLessonId(row.getLessonId());
        dto.setTextbookName(row.getTextbookName());
        dto.setUnitName(row.getUnitName());
        dto.setLessonTitle(row.getLessonTitle());
        dto.setLastScore(row.getLastScore());
        dto.setPracticeCount(row.getPracticeCount());
        dto.setLastPracticedAt(row.getLastPracticedAt());
        return dto;
    }

    private static void fillSummary(ReadingRecordSummaryDTO dto, ReadingRecordEntity entity) {
        dto.setId(entity.getId());
        dto.setTotalScore(entity.getTotalScore());
        dto.setPracticedCount(entity.getPracticedCount());
        dto.setTotalCount(entity.getTotalCount());
        dto.setCompleted(entity.getCompleted() != null && entity.getCompleted() == 1);
        dto.setPracticedAt(entity.getPracticedAt());
    }
}
