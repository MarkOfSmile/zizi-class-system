package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业课文快照业务对象。
 */
@Getter
@Setter
public class HomeworkLessonDTO {

    /** 快照 id */
    private Long id;

    /** 原课文 id */
    private Long lessonId;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String title;

    /** 作业内顺序 */
    private Integer sort;

    /** 是否有音频 */
    private boolean audioReady;

    /** 快照对应的原课文音频版本，与课本练习共用音频缓存 */
    private String audioVersion;

    /** 音频时长（毫秒） */
    private Integer audioDurationMs;

    /** 句子列表 */
    private List<HomeworkSentenceDTO> sentences = new ArrayList<>();
}
