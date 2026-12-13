package cn.fish.cloud.classbuddy.core.lesson.content.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 教材板块：框选比例、文字、句子与音频元数据。
 */
@Getter
@Setter
public class LessonSectionDTO {

    /** 板块 id */
    private Long sectionId;

    /** 板块编号（A/B/C/D） */
    private String code;

    /** 板块标题 */
    private String title;

    /** 板块顺序 */
    private int sort;

    /** 板块框左上角 x（相对页图 0~1） */
    private double boxX;

    /** 板块框左上角 y（相对页图 0~1） */
    private double boxY;

    /** 板块框宽度（相对页图 0~1） */
    private double boxW;

    /** 板块框高度（相对页图 0~1） */
    private double boxH;

    /** 板块文字（无文字为空串） */
    private String text;

    /** 是否包含逐句时间轴 */
    private boolean hasSentenceTiming;

    /** 句子列表 */
    private List<LessonSentenceDTO> sentences;

    /** 板块音频；无音频为空 */
    private LessonAudioDTO audio;
}
