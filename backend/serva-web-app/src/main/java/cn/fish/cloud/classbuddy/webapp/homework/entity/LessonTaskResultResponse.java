package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 单篇课文逐句结果响应。
 */
@Getter
@Setter
public class LessonTaskResultResponse {

    /** 快照 id */
    private Long lessonSnapshotId;

    /** 课文标题 */
    private String title;

    /** 句子结果 */
    private List<SentenceResultResponse> sentences = new ArrayList<>();
}
