package cn.fish.cloud.classbuddy.core.homework.support;

import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkLessonDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkSentenceDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkLessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;
import com.alibaba.fastjson2.JSON;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业课文快照支持：句子 JSON 序列化与快照转换。
 */
public final class HomeworkSnapshotSupport {

    private HomeworkSnapshotSupport() {
    }

    /**
     * 课文句子转快照句子。
     *
     * @param sentences 课文句子
     * @return 快照句子
     */
    public static List<HomeworkSentenceDTO> fromSentences(List<LessonSentenceEntity> sentences) {
        List<HomeworkSentenceDTO> result = new ArrayList<>();
        if (sentences == null) {
            return result;
        }
        for (LessonSentenceEntity sentence : sentences) {
            HomeworkSentenceDTO dto = new HomeworkSentenceDTO();
            dto.setSeq(sentence.getSeq());
            dto.setText(sentence.getText());
            dto.setStartMs(sentence.getStartMs());
            dto.setEndMs(sentence.getEndMs());
            result.add(dto);
        }
        return result;
    }

    /**
     * 句子快照序列化为 JSON 文本。
     *
     * @param sentences 快照句子
     * @return JSON 文本
     */
    public static String toJson(List<HomeworkSentenceDTO> sentences) {
        return JSON.toJSONString(sentences == null ? List.of() : sentences);
    }

    /**
     * 解析句子快照 JSON；损坏时返回空列表。
     *
     * @param snapshot JSON 文本
     * @return 快照句子
     */
    public static List<HomeworkSentenceDTO> parse(String snapshot) {
        if (snapshot == null || snapshot.isBlank()) {
            return List.of();
        }
        try {
            List<HomeworkSentenceDTO> sentences = JSON.parseArray(snapshot, HomeworkSentenceDTO.class);
            return sentences == null ? List.of() : sentences;
        }
        catch (RuntimeException e) {
            return List.of();
        }
    }

    /**
     * 快照实体转业务对象。
     *
     * @param entity 快照实体
     * @return 课文快照业务对象
     */
    public static HomeworkLessonDTO toDto(HomeworkLessonEntity entity) {
        HomeworkLessonDTO dto = new HomeworkLessonDTO();
        dto.setId(entity.getId());
        dto.setLessonId(entity.getLessonId());
        dto.setTextbookName(entity.getTextbookName());
        dto.setUnitName(entity.getUnitName());
        dto.setTitle(entity.getLessonTitle());
        dto.setSort(entity.getSort());
        dto.setAudioReady(entity.getAudioReady() != null && entity.getAudioReady() == 1);
        dto.setAudioVersion(entity.getAudioVersion());
        dto.setAudioDurationMs(entity.getAudioDurationMs());
        dto.setSentences(new ArrayList<>(parse(entity.getSentenceSnapshot())));
        return dto;
    }

    /**
     * 查找快照中的指定句序。
     *
     * @param sentences 快照句子
     * @param seq       句序
     * @return 句子；不存在返回 null
     */
    public static HomeworkSentenceDTO findSentence(List<HomeworkSentenceDTO> sentences, Integer seq) {
        if (seq == null) {
            return null;
        }
        for (HomeworkSentenceDTO sentence : sentences) {
            if (seq.equals(sentence.getSeq())) {
                return sentence;
            }
        }
        return null;
    }
}
