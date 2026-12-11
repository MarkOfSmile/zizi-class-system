package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 单篇课文的逐句结果。
 */
@Getter
@Setter
public class LessonTaskResultDTO {

    /** 快照 id */
    private Long lessonSnapshotId;

    /** 课文标题 */
    private String title;

    /** 句子结果列表 */
    private List<SentenceResultDTO> sentences = new ArrayList<>();
}
